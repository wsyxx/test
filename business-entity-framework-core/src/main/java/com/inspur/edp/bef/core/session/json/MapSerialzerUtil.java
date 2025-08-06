package com.inspur.edp.bef.core.session.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.inspur.edp.cef.designtime.api.json.SerializerUtils;
import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import io.iec.edp.caf.commons.utils.InvokeService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;

/**
 * Map序列化工具类
 * @author: wangmj
 * @date: 2025/4/18
 * @Description:
 **/
@Slf4j
public class MapSerialzerUtil {
    public static void writeMap(JsonGenerator generator, Map<String, Object> map) throws IOException {
        // 开始写入对象
        SerializerUtils.writeStartObject(generator);
        //循环写入键值对
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            // 写入键
            generator.writeFieldName(key);
            // 写入值
            writeValue(generator, value);
        }
        // 结束写入对象
        SerializerUtils.writeEndObject(generator);
    }

    @SneakyThrows
    public static Map<String, Object> readMap(JsonParser jsonParser, String className) {
        Map<String, Object> map =createInstance(className);
        while (jsonParser.nextToken() != JsonToken.END_OBJECT) {
            // 获取键
            String key = jsonParser.getCurrentName();
            if(jsonParser.getCurrentToken()==JsonToken.FIELD_NAME) {
                //移动到value部分，以继续读取
                jsonParser.nextToken();
            }
            // 读取值
            Object value = readValue(jsonParser);
            if(value != null){
                map.put(key, value);
            }
        }
        return map;
    }

    @SneakyThrows
    private static void writeValue(JsonGenerator jsonGenerator, Object value) {
        if(value == null){
            jsonGenerator.writeNull();
        }
        else  if (value instanceof String) {
            jsonGenerator.writeString((String) value);
        } else if (value instanceof Integer) {
            jsonGenerator.writeNumber((Integer) value);
        } else if (value instanceof Float) {
            jsonGenerator.writeNumber((Float) value);
        } else if (value instanceof Boolean) {
            jsonGenerator.writeBoolean((Boolean) value);
        } else if (value instanceof Long) {
            jsonGenerator.writeNumber((Long) value);
        } else if (value instanceof Map) {
            // 开始写入对象
            SerializerUtils.writeStartObject(jsonGenerator);
            // 写入类型
            SerializerUtils.writePropertyName(jsonGenerator,value.getClass().getName());
            // 递归处理嵌套的Map
            writeMap(jsonGenerator, (Map<String, Object>) value);
            // 结束写入对象
            SerializerUtils.writeEndObject(jsonGenerator);
        } else {
            // 开始写入对象
            SerializerUtils.writeStartObject(jsonGenerator);
            //防止有些对象无法序列化，导致清理上下文时出错影响原来的逻辑
            try{
                // 写入类型、值
                DataSerializer dataSerializer = SerializerFactory.getSerializer(SerializeType.Json);
                SerializerUtils.writePropertyValue(jsonGenerator,value.getClass().getName(), dataSerializer.serializeToString(value));
            }
            catch (Throwable throwable){
                log.error("bizContext serialize error", throwable);
            }

            // 结束写入对象
            SerializerUtils.writeEndObject(jsonGenerator);
        }
    }

    /**
     * 实例化Map对象或者实现类对象(HashTable、LinkedHashMap等)
     * @param className
     * @return
     */
    @SneakyThrows
    private static Map createInstance(String className){
        if("java.util.HashMap".equals(className)){
            return new HashMap();
        }
        // 1.根据name获取Class
        Class<?> clazz = Class.forName(className);
        // 2.获取无参构造方法
        Constructor<?> constructor = clazz.getDeclaredConstructor();
        // 3.若构造方法是私有的，需设置可访问性（可选）
        if (!constructor.isAccessible()) {
            constructor.setAccessible(true);
        }
        // 4.实例化对象并强制转换为Map
        return (Map) constructor.newInstance();
    }
    @SneakyThrows
    private static Object readValue(JsonParser jsonParser) throws IOException {
        JsonToken token = jsonParser.currentToken();
        if(token == JsonToken.VALUE_NULL){
            return null;
        }
        if (token == JsonToken.VALUE_STRING) {
            return jsonParser.getValueAsString();
        } else if (token == JsonToken.VALUE_NUMBER_INT) {
            return jsonParser.getIntValue();
        } else if (token == JsonToken.VALUE_NUMBER_FLOAT) {
            return jsonParser.getFloatValue();
        } else if (token == JsonToken.VALUE_TRUE || token == JsonToken.VALUE_FALSE) {
            return jsonParser.getBooleanValue();
        } else if (token == JsonToken.START_OBJECT) {
            //移动到Field_Name
            jsonParser.nextToken();
            //序列化时出错，或者本身对象就是个NULL: {}
            if(jsonParser.getCurrentToken() == JsonToken.END_OBJECT){
                return null;
            }
            else {
                // 获取type
                String type = jsonParser.getCurrentName();
                //移动到Value_STRING 或 Start_OBJECT
                jsonParser.nextToken();
                Object value = null;
                if(isMapClass(type)){
                    // 递归处理嵌套的 HashMap
                    value = readMap(jsonParser, type);
                }else{
                    String jsonValue = jsonParser.getValueAsString();
                    Class clazz = Class.forName(type);
                    DataSerializer dataSerializer = SerializerFactory.getDeserializer(SerializeType.Json);
                    value =  dataSerializer.deserialize(jsonValue,clazz);
                }
                //移动到end_Object
                jsonParser.nextToken();
                return value;
            }
        } else if (token == JsonToken.START_ARRAY) {
            //移动到Field_Name
            jsonParser.nextToken();
            // 获取type
            String type = jsonParser.getCurrentName();
            //移动到Value_STRING 或 Start_OBJECT
            jsonParser.nextToken();
            Object value = null;
            if(isMapClass(type)){
                // 递归处理嵌套的 HashMap
                value = readMap(jsonParser, type);
            }else{
                String jsonValue = jsonParser.getValueAsString();
                Class clazz = Class.forName(type);
                DataSerializer dataSerializer = SerializerFactory.getDeserializer(SerializeType.Json);
                value =  dataSerializer.deserialize(jsonValue,clazz);
            }
            //移动到end_Object
            jsonParser.nextToken();
            return value;

        } else {
            throw new IOException("Unsupported JSON token: " + token);
        }
    }

    /**
     * 判断给定类型是否实现Map接口
     * @param typeName
     * @return
     */
    private static boolean isMapClass(String typeName){
        boolean isMap = false;
        try{
            Class type = Class.forName(typeName);
            if(java.util.Map.class.isAssignableFrom(type)){
                isMap = true;
            }
        }
        catch (Throwable throwable){
            log.error("未识别的类型:{}", typeName, throwable);
        }
        return isMap;
    }
}
