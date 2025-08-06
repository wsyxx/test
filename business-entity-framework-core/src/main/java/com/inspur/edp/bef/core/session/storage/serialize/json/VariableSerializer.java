package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.variable.core.exception.VariableRunTimeException;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Nonnull;
import java.util.HashMap;

/**
 * 变量序列化器
 */
@Slf4j
public class VariableSerializer {
    /**
     * 序列化变量
     * @param variables
     */
    public String serialize(HashMap<String,Object> variables){
        if(variables==null || variables.isEmpty())
            return "";
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
		module.addSerializer(HashMap.class, new VariableDataJsonSerializer());
        mapper.registerModule(module);
        try {
            return (mapper.writeValueAsString(variables));
        } catch (JsonProcessingException e) {
            throw new VariableRunTimeException(e);
        }
    }

    /**
     * 反序列化变量
     * @param sessionItemNode
     *
     */
    public HashMap<String, Object> deserialize(@Nonnull JsonNode sessionItemNode){
        JsonNode jsonNode = sessionItemNode.get("variables");
        if(jsonNode==null || jsonNode.isNull()) {
            return null;
        }
        String variableJson = sessionItemNode.get("variables").asText();
        return deserialize(variableJson);
    }

    public HashMap<String, Object> deserialize(String variableJson){
        if(org.apache.commons.lang3.StringUtils.isEmpty(variableJson)){
            return null;
        }
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(HashMap.class, new VariableDataJsonDeSerializer());
        mapper.registerModule(module);
        HashMap<String, Object> variableData = null;
        try {
            variableData = mapper.readValue(variableJson, HashMap.class);
        } catch (JsonProcessingException e) {
            throw new BefRunTimeBaseException("", e);
        }
        return variableData;
    }

}
