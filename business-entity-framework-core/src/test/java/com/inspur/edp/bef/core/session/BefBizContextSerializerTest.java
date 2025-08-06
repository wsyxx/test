package com.inspur.edp.bef.core.session;

import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import io.iec.edp.caf.core.context.BizContextExpirationPolicy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.*;

public class BefBizContextSerializerTest {

    @Test
    public void serializeMapTest(){

        HashMap<String,Object> map = new HashMap<>();
        map.put("a","字符串");
        map.put("b",123.04);
        map.put("c",true);
        map.put("d",new Person("Tom's son",10));
//        map.put("d11",new Person2("Tom's son",10));

        DataSerializer serializer = SerializerFactory.getSerializer(SerializeType.Json);
        String json = serializer.serializeToString(map);

        HashMap<String,Object> map2 = serializer.deserialize(json,HashMap.class);

        System.out.println(map2.get("d").getClass().getName());
        assert !map2.get("d").getClass().getName().contains("Person");
    }

    @Test
    public void serializeTest(){
        BefBizContextSerializer serializer = new BefBizContextSerializer();
        BefBizContext befBizContext = new BefBizContext("aaa", ZonedDateTime.now(), null,
                new BizContextExpirationPolicy() {
                    @Override
                    public boolean isExpired() {
                        return false;
                    }
                });
        befBizContext.setSessionId("sessiaaaa");
        Object json = serializer.serialize(befBizContext);
        BefBizContext befBizContext2 = serializer.deserialize(json, BefBizContext.class);

        Hashtable hashTable = new Hashtable<>();
        hashTable.put("a","字符串");
        hashTable.put("b",123.04);
        hashTable.put("c",true);
        hashTable.put("d",new Person("Tom's son",10));

        befBizContext.put("hashTable", hashTable);

        LinkedHashMap linkedHashMap = new LinkedHashMap();
        linkedHashMap.put("1", "1");
        linkedHashMap.put("2", "2");
        linkedHashMap.put("3", "3");
        linkedHashMap.put("4", hashTable);
        befBizContext.put("linkedHashMap", linkedHashMap);

        json = serializer.serialize(befBizContext);
        befBizContext2 = serializer.deserialize(json, BefBizContext.class);
        String json2 = (String) serializer.serialize(befBizContext2);

        assert  json.equals(json2);
        //普通字符串Test
        befBizContext.getItems().clear();
        befBizContext.put("a","字符串");
        befBizContext.put("b",123.04);
        befBizContext.put("c",true);
        befBizContext.put("a1", 123);
        befBizContext.put("a2", (float)123.04);
        befBizContext.put("a3", new BigDecimal("123.04"));
        java.util.Date date = new Date();
        befBizContext.put("a4", date);
        json = serializer.serialize(befBizContext);
        befBizContext2 = serializer.deserialize(json, BefBizContext.class);
        assert "字符串".equals(befBizContext2.get("a"));
        assert (double) 123.04 == (double)befBizContext2.get("b");
        assert (boolean)befBizContext2.get("c");
        assert 123 == (int)befBizContext2.get("a1");
        assert  (float)123.04 == (float)befBizContext2.get("a2");
        assert (new BigDecimal("123.04")).compareTo((BigDecimal) befBizContext2.get("a3")) == 0;
        json2 = (String) serializer.serialize(befBizContext2);
        assert  json.equals(json2);
        assert befBizContext.getSessionId().equals(befBizContext2.getSessionId());


        HashMap<String,Object> map = new HashMap<>();
        map.put("a","字符串");
        map.put("b",123.04);
        map.put("c",true);
        map.put("d",new Person("Tom's son",10));
        befBizContext.put("d", map);
        befBizContext.put("e", new Person("Tom",40));
        BigDecimal bigDecimal =  new BigDecimal(40.2);
        befBizContext.put("f",bigDecimal);
        befBizContext.setSessionId("sessiaaaa");

        HashMap<String, Object> testMap = new HashMap<>();
        testMap.put("test1", "123");
        testMap.put("person", new Person("Tom",40));
        List<String> list = new ArrayList<>();
        list.add("11");
        list.add("12");
        list.add("13");
        testMap.put("list", list);
        testMap.put("b1", 123);
        testMap.put("b2", true);
        testMap.put("b3", 123.04);
        testMap.put("b4", map);
        befBizContext.put("g", testMap);

        HashSet<String> hashSet = new HashSet<>();
        hashSet.add("11");
        hashSet.add("12");
        hashSet.add("13");
        befBizContext.put("hashset", hashSet);

        Hashtable hashTable2 = new Hashtable<>();
        hashTable2.put("a","字符串");
        hashTable2.put("b",123.04);
        hashTable2.put("c",true);
        hashTable2.put("d",new Person("Tom's son",10));
        befBizContext.put("hashTable", hashTable2);
        befBizContext.put("c1", testMap);
        befBizContext.put("c2", 123);
        befBizContext.put("c3", "123");
        befBizContext.put("c4", list);
        befBizContext.put("c6", hashTable2);
        json = serializer.serialize(befBizContext);
        befBizContext2 = serializer.deserialize(json, BefBizContext.class);
        json2 = (String) serializer.serialize(befBizContext2);



        assert  json.equals(json2);
        assert befBizContext.getSessionId().equals(befBizContext2.getSessionId());
        hashTable.put("d11",new Person2("Tom's son",10));
        befBizContext.put("d12", new Person2("Tom's son",10));
        befBizContext.put("c5", null);
        System.out.println(serializer.serialize(befBizContext2));
    }
}


