package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionSerializer;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.api.session.ICefSessionItem;
import com.inspur.edp.cef.spi.session.SessionItemSerializer;
import com.inspur.edp.cef.spi.session.SessionItemSerializerRegistry;
import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import io.iec.edp.caf.commons.utils.InvokeService;
import org.apache.commons.lang3.exception.ExceptionUtils;

import javax.annotation.Nonnull;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Stack;

/**
 * @author zhangweiqing
 * @since 2025/1/13 15:28
 */
public class FuncSessionJsonSerializer implements FuncSessionSerializer {

    static {
        //注册类型的序列化器
        SessionItemSerializerRegistry.register(BEFuncSessionBase.class,
                BEFuncSessionBaseSerializer.class);
    }

    @Override
    public String serialize(FuncSession funcSession) {
        DataSerializer serializer = SerializerFactory.getSerializer(SerializeType.Json);
        ObjectMapper objectMapper = (ObjectMapper) serializer.getObjectMapper();
        ObjectNode funcSessionNode = objectMapper.createObjectNode();
        serializeSessionId(funcSessionNode, funcSession.getSessionId());
        serializeDistributed(funcSessionNode, funcSession.isDistributed());
        serializePersistenceDuration(funcSessionNode, funcSession.getPersistenceDuration());
        serializeCafLastOn(funcSessionNode, funcSession.getCafLastOn());
        serializeLastOn(funcSessionNode, funcSession.getLastOn());
        serializeInvalid(funcSessionNode, funcSession.isInvalid(), funcSession.getInvalidThrowable());
        serializeVersion(funcSessionNode, funcSession.getVersion());
        serializeUserSessionId(funcSessionNode, funcSession.getUserSessionId());
        serializeSessionItemsStack(funcSessionNode, funcSession.getSessionItemsStack(), funcSession);
        return serializer.serializeToString(funcSessionNode);
    }

    private void serializeSessionId(ObjectNode funcSessionNode, String sessionId) {
        funcSessionNode.put("sessionId", sessionId);
    }

    private void serializeDistributed(ObjectNode funcSessionNode, boolean distributed) {
        funcSessionNode.put("distributed", distributed);
    }

    private void serializePersistenceDuration(ObjectNode funcSessionNode, Duration persistenceDuration) {
        Long durationMills = persistenceDuration == null ? null : persistenceDuration.toMillis();
        funcSessionNode.put("persistenceDuration", durationMills);
    }

    private void serializeCafLastOn(ObjectNode funcSessionNode, LocalDateTime cafLastOn) {
        funcSessionNode.putPOJO("cafLastOn", cafLastOn);
    }

    private void serializeLastOn(ObjectNode funcSessionNode, LocalDateTime lastOn) {
        funcSessionNode.putPOJO("lastOn", lastOn);
    }

    private void serializeInvalid(ObjectNode funcSessionNode, boolean invalid, Throwable invalidThrowable) {
        funcSessionNode.put("invalid", invalid);
        if (invalidThrowable != null) {
            String message = invalidThrowable.getMessage();
            String stackTrace = ExceptionUtils.getStackTrace(invalidThrowable);
            funcSessionNode.put("invalidThrowableMessage", message);
            funcSessionNode.put("invalidThrowableStackTrace", stackTrace);
        }
    }

    private void serializeVersion(ObjectNode funcSessionNode, int version) {
        funcSessionNode.put("version", version);
    }

    private void serializeUserSessionId(ObjectNode funcSessionNode, String userSessionId) {
        funcSessionNode.put("userSessionId", userSessionId);
    }

    private void serializeSessionItemsStack(ObjectNode funcSessionNode, Stack<Map<String, ICefSessionItem>> sessionItemsStack, FuncSession funcSession) {
        if (sessionItemsStack == null) {
            return;
        }

        ArrayNode sessionItemsStackArrayNode = funcSessionNode.putArray("sessionItemsStack");
        for (Map<String, ICefSessionItem> sessionItemMap : sessionItemsStack) {
            if (sessionItemMap == null || sessionItemMap.isEmpty()) {
                sessionItemsStackArrayNode.addNull();
            } else if (sessionItemMap instanceof FuncSession.SessionItemMap) {
                serializeSessionItemMap(sessionItemsStackArrayNode, (FuncSession.SessionItemMap) sessionItemMap, funcSession);
            } else {
                //不支持的SessionItemMap类型：{0}
                throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5092, sessionItemMap.getClass().getName());
            }
        }
    }

    public void serializeSessionItemMap(@Nonnull ArrayNode sessionItemsStackArrayNode, @Nonnull FuncSession.SessionItemMap sessionItemMap, @Nonnull FuncSession funcSession) {
        ObjectNode sessionItemMapNode = sessionItemsStackArrayNode.addObject();
        for (Map.Entry<String, ICefSessionItem> entry : sessionItemMap.entrySet()) {
            String key = entry.getKey();
            ICefSessionItem value = entry.getValue();

            if (value != null) {
                ObjectNode sessionItemNode = sessionItemMapNode.putObject(key);
                //把ICefSessionItem的类型记入序列化结果，以反序列化时明确类型
                sessionItemNode.put("sessionItemClassName", value.getClass().getName());
                //查找并实例化序列化器
                Class<SessionItemSerializer> serializerClass = SessionItemSerializerRegistry.get(value.getClass());
                SessionItemSerializer serializer = (SessionItemSerializer) InvokeService.createInstance(serializerClass);
                //执行序列化
                serializer.serialize(sessionItemNode, value);
            }
        }
    }
}
