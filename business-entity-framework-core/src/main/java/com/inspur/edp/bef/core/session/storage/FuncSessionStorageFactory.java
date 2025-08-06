package com.inspur.edp.bef.core.session.storage;

import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.storage.impl.FuncSessionStorageImpl;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import io.iec.edp.caf.caching.api.Cache;
import io.iec.edp.caf.caching.api.CacheManager;
import io.iec.edp.caf.caching.cache.LayeringCache;
import io.iec.edp.caf.caching.cache.redis.RedisCache;
import io.iec.edp.caf.caching.serializer.DefaultJsonSerializer;
import io.iec.edp.caf.caching.setting.LayeringCacheSetting;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;

import javax.annotation.Nonnull;
import java.util.concurrent.TimeUnit;

/**
 * 获取FuncSession存储器的总入口
 *
 * @author zhangweiqing
 * @since 2025/1/8 17:04
 */
@Slf4j
public class FuncSessionStorageFactory {
    private static volatile FuncSessionStorageImpl funcSessionStorage;
    private static final String FUNCSESSION_CACHE_NAME = "FuncSession";

    public static FuncSessionStorage getStorage() {
        //FuncSessionStorageConfig config = getStorageConfig();
        //目前配置是固定的(Redis、Json、全量数据）。后期要支持配置存储到DB、切换为ProtoBuf存储，验证只保存增量。
        if (funcSessionStorage == null) {
            synchronized (FuncSessionStorageFactory.class) {
                if (funcSessionStorage == null) {
                    CacheManager cacheManager = getCacheManager();
                    LayeringCache funcSessionCache = (LayeringCache) createFuncSessionCache(cacheManager);
                    RedisCache secondCache = (RedisCache) funcSessionCache.getSecondCache();
                    if (secondCache == null) {
                        //初始化去粘性缓存失败，未启用Redis
                        throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5086);
                    }
                    RedisTemplate<String, Object> redisTemplate = secondCache.getNativeCache();
                    funcSessionStorage = new FuncSessionStorageImpl(redisTemplate);
                }
            }
        }
        return funcSessionStorage;
    }

    /**
     * 创建FuncSession缓存
     */
    @Nonnull
    private static Cache createFuncSessionCache(CacheManager cacheManager) {
        LayeringCacheSetting layeringCacheSetting = new LayeringCacheSetting.Builder()
                //禁用一级缓存
                .disableFirstCache()
                //开启二级缓存
                .enableSecondCache()
                //二级缓存过期时间
                .secondCacheExpireTime(30)
                //二级缓存过期时间单位
                .secondCacheTimeUnit(TimeUnit.DAYS)
                .dataSerializer(new DefaultJsonSerializer())
                .depict("FuncSessionStore")
                .build();

        Cache cache = cacheManager.getCache(FUNCSESSION_CACHE_NAME, layeringCacheSetting);
        log.info("{} cache created", FUNCSESSION_CACHE_NAME);
        return cache;
    }

    @Nonnull
    private static CacheManager getCacheManager() {
        CacheManager cacheManager = SpringBeanUtils.getBean(CacheManager.class);
        if (cacheManager == null) {
            //Bean还没有加载完成时，可能获取到null值，抛出异常
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5085);
        }
        return cacheManager;
    }
}
