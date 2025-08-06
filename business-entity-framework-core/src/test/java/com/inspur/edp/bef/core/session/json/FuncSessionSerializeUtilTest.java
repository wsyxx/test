package com.inspur.edp.bef.core.session.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.core.lock.GroupDataIdsPair;
import com.inspur.edp.bef.core.lock.LockServiceItem;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.storage.serialize.FuncSessionSerializerFactory;
import com.inspur.edp.bef.core.session.storage.serialize.json.LockServiceItemSerializer;
import com.inspur.edp.cef.api.buffer.ICefBuffer;
import com.inspur.edp.cef.core.buffer.base.CefBuffer;
import com.inspur.edp.cef.entity.accessor.base.IAccessor;
import com.inspur.edp.cef.entity.entity.IEntityData;
import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FuncSession序列化单元测试
 */
class FuncSessionSerializeUtilTest {

    @Test
    public void hashmapSerialize() throws JsonProcessingException {
        DataSerializer serializer = SerializerFactory.getSerializer(SerializeType.Json);
        ObjectMapper objectMapper = (ObjectMapper) serializer.getObjectMapper();
        ObjectNode funcSessionNode = objectMapper.createObjectNode();
        HashMap<String, String> map = new HashMap<>();
        map.put("aa", "123");
        map.put("bb", "234");
        funcSessionNode.putPOJO("map", map);
        //String json = serializer.serializeToString(map);
        System.out.println(funcSessionNode);
    }

    @Test
    public void lockServiceItemSerialize() throws JsonProcessingException {
        DataSerializer serializer = SerializerFactory.getSerializer(SerializeType.Json);
        ObjectMapper objectMapper = (ObjectMapper) serializer.getObjectMapper();
        ObjectNode funcSessionNode = objectMapper.createObjectNode();

        List<GroupDataIdsPair> baseLocks = new ArrayList<>();
        GroupDataIdsPair pair = new GroupDataIdsPair();
        pair.setGroupId("groupid01");
        pair.getDataIds().add("dataId01");
        baseLocks.add(pair);
        LockServiceItem item = new LockServiceItem("beType1", baseLocks, null);

        LockServiceItemSerializer lockServiceItemSerializer = new LockServiceItemSerializer();
        lockServiceItemSerializer.serialize(funcSessionNode, item);

        String json = serializer.serializeToString(funcSessionNode);
        System.out.println(json);

        JsonNode jsonNode = objectMapper.readTree(json);
        LockServiceItem item2 = lockServiceItemSerializer.deserialize(jsonNode);

        Assertions.assertEquals(item.getBaseLocks().get(0).getGroupId(), item2.getBaseLocks().get(0).getGroupId());
    }

    @Test
    void serialize() {
        //测试为isUsing为true时的序列化
        FuncSession funcSession = new FuncSession();
        funcSession.setSessionId("befSessionId");
        funcSession.setUserSessionId("userSessionId");
        funcSession.setCafLastOn(LocalDateTime.now());
        BEFuncSessionBase sessionItem = new BEFuncSessionBase(funcSession, "betype", "basicBeType", new DemoBEManager());
        sessionItem.getRepositoryVariables().put("var1", "value1");
        sessionItem.getRepositoryVariables().put("var2", "value2");

        Map<Integer, ICefBuffer> map = new HashMap<>();
        IEntityData data = new DemoEntityData();
        data.setID("demodata01");
        data.setValue("aa", "aaa");
        data.setValue("bb", "bbb");
        IAccessor accessor = new DemoEntityAccessor(data);
        map.put(1, new CefBuffer(accessor));
        //sessionItem.getBuffers().put("demodata01",map);
        funcSession.getSessionItems().put("beType", sessionItem);

//        String json = FuncSessionSerializerFactory.getSerializer().serialize(funcSession);
//        System.out.println(json);
//        FuncSessionSerializerFactory.getDeserializer().deserialize(json);
    }
}
