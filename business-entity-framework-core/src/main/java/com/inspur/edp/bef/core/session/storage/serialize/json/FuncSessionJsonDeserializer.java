package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionDeserializer;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.api.session.ICefSessionItem;
import com.inspur.edp.cef.spi.session.DeserializationContext;
import com.inspur.edp.cef.spi.session.SessionItemSerializer;
import com.inspur.edp.cef.spi.session.SessionItemSerializerRegistry;
import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import io.iec.edp.caf.commons.utils.InvokeService;
import io.iec.edp.caf.commons.utils.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.Map;

/**
 * @author zhangweiqing
 * @since 2025/1/8 9:15
 */
public class FuncSessionJsonDeserializer implements FuncSessionDeserializer {
    @Override
    public FuncSession deserialize(String funcSessionString) {
        try {
            DataSerializer serializer = SerializerFactory.getSerializer(SerializeType.Json);
            ObjectMapper objectMapper = (ObjectMapper) serializer.getObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(funcSessionString);

            //读取关键属性
            Duration persistenceDuration = getPersistenceDuration(jsonNode);

            //实例化funcsession对象
            FuncSession funcSession = new FuncSession(persistenceDuration, true); //使用分布式存储的，分布式标记永远为true

            //读取其它基本属性
            funcSession.setVersion(getIntegerFieldValue(jsonNode, "version"));
            funcSession.setSessionId(getStringFieldValue(jsonNode, "sessionId"));
            funcSession.setUserSessionId(getStringFieldValue(jsonNode, "userSessionId"));
            funcSession.setCafLastOn(getCafLastOn(objectMapper, jsonNode));
            funcSession.setInvalid(getBooleanFieldValue(jsonNode, "invalid", false));

            //反序列化ICefSessionitem
            deserializeSessionItemsStack(jsonNode, funcSession);

            return funcSession;
        } catch (Exception e) {
            //反序列化业务实体会话失败
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5084, e);
        }
    }

    private Duration getPersistenceDuration(JsonNode jsonNode) {
        Long persistenceDurationMills = getLongFieldValue(jsonNode, "persistenceDuration");
        return persistenceDurationMills == null ? null : Duration.ofMillis(persistenceDurationMills);
    }

    private LocalDateTime getCafLastOn(ObjectMapper mapper, JsonNode jsonNode) {
        String dateOfFormatString = jsonNode.get("cafLastOn").asText();
        if (StringUtils.isEmpty(dateOfFormatString))
            return null;
        return LocalDateTime.parse(dateOfFormatString);
    }

    private LocalDateTime getLastOn(ObjectMapper mapper, JsonNode jsonNode) throws IllegalArgumentException {
        try {
            return mapper.treeToValue(jsonNode.get("lastOn"), LocalDateTime.class);
        } catch (Throwable throwable) {
            throw new IllegalArgumentException("lastOn");
        }
    }

    private boolean getBooleanFieldValue(JsonNode jsonNode, String fieldName, boolean defaultValue) {
        return jsonNode.get(fieldName).asBoolean(defaultValue);
    }

    private Integer getIntegerFieldValue(JsonNode jsonNode, String fieldName) {
        JsonNode valueNode = jsonNode.get(fieldName);
        if (valueNode == null || valueNode.isNull()) {
            return null;
        } else {
            return valueNode.intValue();
        }
    }

    private Long getLongFieldValue(JsonNode jsonNode, String fieldName) {
        JsonNode valueNode = jsonNode.get(fieldName);
        if (valueNode == null || valueNode.isNull()) {
            return null;
        } else {
            return valueNode.longValue();
        }
    }

    private String getStringFieldValue(JsonNode jsonNode, String fieldName) {
        JsonNode valueNode = jsonNode.get(fieldName);
        if (valueNode == null || valueNode.isNull()) {
            return null;
        } else {
            return valueNode.asText();
        }
    }

    private void deserializeSessionItemsStack(JsonNode funcSessionNode, FuncSession funcSession) {
        if (funcSessionNode == null) {
            return;
        }
        JsonNode sessionItemsStackJsonNode = funcSessionNode.get("sessionItemsStack");
        //如果节点为null、空 或 非数组节点，直接返回
        if (sessionItemsStackJsonNode.isNull() || sessionItemsStackJsonNode.isEmpty() || !sessionItemsStackJsonNode.isArray())
            return;

        //Stack<Map>节点
        ArrayNode sessionItemsStackArrayNode = (ArrayNode) sessionItemsStackJsonNode;

        //构造反序列化上下文
        DeserializationContext deserializationContext = new DeserializationContext();
        deserializationContext.putAttribute("funcSession", funcSession);

        Map<String, ICefSessionItem> sessionItemMap = null;
        int index = 0;
        //循环
        for (JsonNode sessionItemMapNode : sessionItemsStackArrayNode) {
            //创建FuncSession，其内部默认添加了一个Map，第一个节点直接向Map中添加
            if (index == 0) {
                sessionItemMap = funcSession.getSessionItems();
            } else {
                sessionItemMap = funcSession.newSessionItemMap();
                funcSession.sessionItemsStack.push(sessionItemMap);
            }
            deserializationContext.putAttribute("sessionItemMap", sessionItemMap);

            //对应Map<String, ICefSessionItem>
            Iterator<Map.Entry<String, JsonNode>> fields = sessionItemMapNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String key = entry.getKey();
                JsonNode sessionItemNode = entry.getValue();
                String className = sessionItemNode.get("sessionItemClassName").asText();
                //调用对应的序列化器，执行反序列化
                Class<SessionItemSerializer> serializerClass = SessionItemSerializerRegistry.get(className);
                SessionItemSerializer serializer = (SessionItemSerializer) InvokeService.createInstance(serializerClass);
                ICefSessionItem sessionItem = serializer.deserialize(key, sessionItemNode, deserializationContext);
                //将sessionItem加入Map
                if (!sessionItemMap.containsKey(key)) {
                    sessionItemMap.put(key, sessionItem);
                }
            }
            index++;
        }
    }
}
