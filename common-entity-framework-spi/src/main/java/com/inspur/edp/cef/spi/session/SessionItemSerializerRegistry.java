package com.inspur.edp.cef.spi.session;

import com.inspur.edp.cef.entity.exception.CefRuntimeBaseException;
import com.inspur.edp.cef.spi.exception.ExceptionCode;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SessionItem序列化器注册类
 */
public class SessionItemSerializerRegistry {
    private static final ConcurrentHashMap<Class, Class> registration = new ConcurrentHashMap<>();

    /**
     * 注册SessionItem类型及其序列化器类型
     * @param sessionItemClass
     * @param serializerClass
     */
    public static void register(@Nonnull Class sessionItemClass, @Nonnull Class serializerClass){
        if(!SessionItemSerializer.class.isAssignableFrom(serializerClass)) {
            throw new UnsupportedOperationException("Class does not implement CefSessionItemSerializer");
        }

        registration.putIfAbsent(sessionItemClass,serializerClass);
    }

    /**
     * 根据对象类型，返回序列化器类型
     * @param sessionItemClass
     * @return
     */
    public static Class get(@Nonnull Class sessionItemClass){
        if(registration.containsKey(sessionItemClass)) {
            return registration.get(sessionItemClass);
        }
        throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_3068, String.valueOf(sessionItemClass));
    }

    /**
     * 根据对象类型，返回序列化器类型
     * @param className
     * @return
     */
    public static Class get(@Nonnull String className){
        for (Map.Entry<Class, Class> entry : registration.entrySet()) {
            if(className.equals(entry.getKey().getName())){
                return entry.getValue();
            }
        }
        throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_3068, className);
    }
}
