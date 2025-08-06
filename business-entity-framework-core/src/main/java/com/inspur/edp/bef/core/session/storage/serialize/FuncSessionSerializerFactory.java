package com.inspur.edp.bef.core.session.storage.serialize;

import com.inspur.edp.bef.core.session.storage.serialize.json.FuncSessionJsonDeserializer;
import com.inspur.edp.bef.core.session.storage.serialize.json.FuncSessionJsonSerializer;

/**
 * FuncSession的序列化工厂类
 *
 * @author zhangweiqing
 * @since 2025/1/13 9:27
 */
public class FuncSessionSerializerFactory {
    public static FuncSessionSerializer getSerializer() {
        return new FuncSessionJsonSerializer();
    }

    public static FuncSessionDeserializer getDeserializer() {
        return new FuncSessionJsonDeserializer();
    }
}
