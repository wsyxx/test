package com.inspur.edp.bef.core.session.storage.impl;

import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.storage.FuncSessionStorage;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionDeserializer;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionSerializer;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionSerializerFactory;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import io.iec.edp.caf.caching.manager.RedisClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Redis存储，redis内部结构：
 * <pre>
 * 1. ${sessionId}: FuncSession的版本号，int类型
 * 2. ${sessionId}-sversion: SchemaVersion，int类型
 * 3. ${sessionId}-using: 是否正在使用，boolean类型
 * 4. ${sessionId}-count: FunSession的切片数量，所有切片合起来是完整内容，int类型
 * 5. ${sessionId}-${index}: 第index个切面的内容，String类型
 *
 * </pre>
 *
 * @author zhangweiqing
 * @since 2025/2/21 15:18
 */
@Slf4j
public class FuncSessionStorageImpl implements FuncSessionStorage {
    /**
     * 当前应用的版本号，当FuncSession和其包含的对象结构发生变化，或序列化器发生变化时，需要更改此版本号，避免错误读取到老数据
     */
    public static final int SCHEMA_VERSION = 1;
    private static final int SLICE_SIZE = 100000;//分片大小，默认100K
    private static final String SESSION_DELETED_EVENT_TOPIC = "FuncSessionDeleted";
    private final FuncSessionSerializer serializer;
    private final FuncSessionDeserializer deserializer;
    private final RedisTemplate<String, Object> redisTemplate;

    private final static String SAVE_AND_UNMARK_USING_SCRIPT =
            "local sessionId = KEYS[1]\n" +
                    "local schemaVersion = ARGV[1]\n" +
                    "local version = ARGV[2]\n" +
                    "local sliceCount = tonumber(ARGV[3])\n" +
                    "local content0 = ARGV[4]\n" +
                    "\n" +
                    "local sversionKey = 'FuncSession:' .. sessionId .. '-sversion'\n" +
                    "local versionKey = 'FuncSession:' .. sessionId\n" +
                    "local usingKey = 'FuncSession:' .. sessionId .. '-using'\n" +
                    "local countKey = 'FuncSession:' .. sessionId .. '-count'\n" +
                    "\n" +
                    "local exists = redis.call('exists', versionKey)\n" +
                    "\n" +
                    "if exists == 1 then\n" +
                    "    local oldCount = tonumber(redis.call('GET', countKey) or '0')\n" +
                    "    \n" +
                    "    if oldCount > sliceCount then\n" +
                    "        for i = sliceCount, oldCount - 1 do\n" +
                    "            redis.call('DEL', 'FuncSession:' .. sessionId .. '-' .. i)\n" +
                    "        end\n" +
                    "    end\n" +
                    "end\n" +
                    "\n" +
                    "redis.call('SET', versionKey, version)\n" +
                    "redis.call('SET', sversionKey, schemaVersion)\n" +
                    "redis.call('SET', usingKey, '0')\n" +
                    "redis.call('SET', countKey, sliceCount)\n" +
                    "redis.call('SET', 'FuncSession:' .. sessionId .. '-0', content0)\n" +
                    "\n" +
                    "return 1";

    private final static String GET_AND_MARK_USING_SCRIPT =
            "local sessionId = KEYS[1]\n" +
                    "local schemaVersion = ARGV[1]\n" +
                    "local version = ARGV[2]\n" +
                    "\n" +
                    "local versionKey = 'FuncSession:' .. sessionId\n" +
                    "local sversionKey = 'FuncSession:' .. sessionId .. '-sversion'\n" +
                    "local usingKey = 'FuncSession:' .. sessionId .. '-using'\n" +
                    "local countKey = 'FuncSession:' .. sessionId .. '-count'\n" +
                    "local count0Key = 'FuncSession:' .. sessionId .. '-0'\n" +
                    "\n" +
                    "local exists = redis.call('EXISTS', versionKey)\n" +
                    "if exists == 0 then\n" +
                    "    return '-1'\n" +
                    "end\n" +
                    "\n" +
                    "local using = redis.call('GET', usingKey)\n" +
                    "if using == '1' then\n" +
                    "    return '-2'\n" +
                    "end\n" +
                    "\n" +
                    "local sversion = redis.call('GET', sversionKey)\n" +
                    "if tonumber(sversion) ~= tonumber(schemaVersion) then\n" +
                    "    return '-3'\n" +
                    "end\n" +
                    "\n" +
                    "if version ~= '' then\n" +
                    "    local currentVersion = redis.call('GET', versionKey)\n" +
                    "    if currentVersion == version then\n" +
                    "        redis.call('SET', usingKey, '1')\n" +
                    "        return '0'\n" +
                    "    end\n" +
                    "end\n" +
                    "\n" +
                    "redis.call('SET', usingKey, '1')\n" +
                    "\n" +
                    "local count = redis.call('GET', countKey)\n" +
                    "local content = redis.call('GET', count0Key)\n" +
                    "\n" +
                    "return '1:' .. count .. ':' .. content";

    private static final String REMOVE_SCRIPT =
            "local sessionId = KEYS[1]\n" +
                    "local versionKey = 'FuncSession:' .. sessionId\n" +
                    "local sversionKey = 'FuncSession:' .. sessionId .. '-sversion'\n" +
                    "local usingKey = 'FuncSession:' .. sessionId .. '-using'\n" +
                    "local countKey = 'FuncSession:' .. sessionId .. '-count'\n" +
                    "if redis.call('EXISTS', versionKey) == 0 then\n" +
                    "    return 0\n" +
                    "end\n" +
                    "local oldCount = 0\n" +
                    "if redis.call('EXISTS', countKey) == 1 then\n" +
                    "    oldCount = tonumber(redis.call('GET', countKey))\n" +
                    "    for i = 0, oldCount - 1 do\n" +
                    "        redis.call('DEL', 'FuncSession:' .. sessionId .. '-' .. i)\n" +
                    "    end\n" +
                    "end\n" +
                    "redis.call('DEL', \n" +
                    "    sversionKey,\n" +
                    "    usingKey,\n" +
                    "    countKey,\n" +
                    "    versionKey)\n" +
                    "return oldCount";

    public FuncSessionStorageImpl(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.serializer = FuncSessionSerializerFactory.getSerializer();
        this.deserializer = FuncSessionSerializerFactory.getDeserializer();

        RedisClient redisClient = new RedisClient(redisTemplate);
        //添加FuncSession删除监听
        redisClient.addMessageListener(new FuncSessionDeletedEventListener(), SESSION_DELETED_EVENT_TOPIC);
    }

    @Override
    public void saveAndUnmarkUsing(FuncSession funcSession) {
        String funcSessionId = funcSession.getSessionId();

        String funcSessionString = serializer.serialize(funcSession);
        //分片存储
        List<String> strs = slice(funcSessionString);

        RedisScript<Long> script = new DefaultRedisScript<>(SAVE_AND_UNMARK_USING_SCRIPT, Long.class);

        Object[] args = {
                String.valueOf(SCHEMA_VERSION),
                String.valueOf(funcSession.getVersion()),
                String.valueOf(strs.size()),
                strs.get(0)//存入首个分片
        };
        redisTemplate.execute(script, Collections.singletonList(funcSessionId), args);

        //存入后续分片
        for (int i = 1; i < strs.size(); i++) {
            redisTemplate.opsForValue().set("FuncSession:" + funcSessionId + "-" + i, strs.get(i));
        }
        if(log.isDebugEnabled()) {
            log.debug("FuncSession存储成功，funcSessionId:{}, funcSession长度:{}，分片数量:{}", funcSessionId, funcSessionString.length(), strs.size());
        }
    }

    /**
     * 获取FuncSession并标记正在使用
     *
     * @param funcSessionId 业务实体会话ID
     * @param funcSession 业务实体会话
     *
     */
    public FuncSession getAndMarkUsing(@Nonnull String funcSessionId, @Nullable FuncSession funcSession) {
        RedisScript<String> script = new DefaultRedisScript<>(GET_AND_MARK_USING_SCRIPT, String.class);

        Object[] args = {
                String.valueOf(SCHEMA_VERSION),
                funcSession == null ? "" : String.valueOf(funcSession.getVersion())
        };

        String redisResult = redisTemplate.execute(script, Collections.singletonList(funcSessionId), args);

        //返回值说明
        //"-1": Session不存在
        //"-2": Session正在使用中
        //"-3": Schema版本不匹配
        //"0": 成功响应格式，内存里就是最新
        //"1:count:content0": 成功响应格式，分片数量和首个分片的内容
        if (StringUtils.isEmpty(redisResult)) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5088);
        } else if (redisResult.startsWith("-")) {
            switch (redisResult) {
                case "-1":
                    if(log.isWarnEnabled()) {
                        log.warn("要还原的FuncSession在Redis中不存在，funcSessionId:{}", funcSessionId);
                    }
                    return null;
                case "-2":
                    //当前业务实体会话正在被使用，请关闭菜单后重试
                    throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5089);
                case "-3":
                    //反序列化失败，不识别的业务实体会话字符串，请关闭菜单后重试
                    throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5091);
                default:
                    //获取最新业务实体会话出错，Redis返回未识别的错误码：{0}
                    throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5090);
            }
        } else if (redisResult.startsWith("0")) {
            if(log.isDebugEnabled()) {
                log.debug("从存储中获取FuncSession成功，当前FuncSession已经是最新，funcSessionId:{}", funcSessionId);
            }
            if (funcSession != null) {
                return funcSession;
            } else {
                //理论上不会有这种情况，因为redis脚本中，如果funcSession为空，会返回-1
                //不存在业务实体会话，请关闭菜单重试
                throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5087);
            }
        } else {
            int firstIndex = redisResult.indexOf(':');
            int secondIndex = redisResult.indexOf(':', firstIndex + 1);
            String countStr = redisResult.substring(firstIndex + 1, secondIndex);
            int sliceCount = Integer.parseInt(countStr);
            String content0 = redisResult.substring(secondIndex + 1);
            StringBuilder content = new StringBuilder();
            content.append(content0);
            for (int i = 1; i < sliceCount; i++) {
                String contentSlice = (String) redisTemplate.opsForValue().get("FuncSession:" + funcSessionId + "-" + i);
                content.append(contentSlice);
            }
            FuncSession newFuncSession = deserializer.deserialize(content.toString());
            if(log.isDebugEnabled()) {
                log.debug("从存储中获取FuncSession成功，funcSessionId:{}, funcSession长度:{}，分片数量:{}", funcSessionId, content.length(), sliceCount);
            }
            return newFuncSession;
        }
    }

    @Override
    public void remove(String sessionId) {
        RedisScript<Long> script = new DefaultRedisScript<>(REMOVE_SCRIPT, Long.class);
        Long count = redisTemplate.execute(script, Collections.singletonList(sessionId));
        sendDeletedEvent(sessionId);
        if(log.isDebugEnabled()) {
            log.debug("从存储中移除FuncSession成功，funcSessionId:{}，分片数量:{}", sessionId, count);
        }
    }

    /**
     * 发送删除事件
     */
    private void sendDeletedEvent(String sessionId) {
        redisTemplate.convertAndSend(SESSION_DELETED_EVENT_TOPIC, sessionId);
    }

    /**
     * 对字符串进行分片，分片大小默认为100K
     */
    @Nonnull
    private List<String> slice(@Nonnull String str) {
        int sliceSize = SLICE_SIZE;
        if (str.length() <= sliceSize) {
            return Collections.singletonList(str);
        }
        List<String> strs = new ArrayList<>(str.length() / sliceSize + 1);
        for (int i = 0; i < str.length(); i += sliceSize) {
            strs.add(str.substring(i, Math.min(str.length(), i + sliceSize)));
        }
        return strs;
    }
}
