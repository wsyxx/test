package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.core.lock.GroupDataIdsPair;
import com.inspur.edp.bef.core.lock.LockServiceItem;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;

/**
 * {@link LockServiceItem} 序列化器
 */
public class LockServiceItemSerializer {
    /**
     * 序列化
     */
    public void serialize(@Nonnull ObjectNode parentNode, @Nonnull LockServiceItem item){
        if(item==null){
            parentNode.putNull("lockServiceItem");
        }else {
            ObjectNode lockServiceItemNode = parentNode.putObject("lockServiceItem");
            lockServiceItemNode.put("lockType", item.getLockType());
            serializeGroupIdPairs(lockServiceItemNode, "baseLocks", item.getBaseLocks());
            serializeGroupIdPairs(lockServiceItemNode, "currentLocks", item.getCurrentLocks());
        }
    }


    /**
     * 序列化 Transaction 级别的缓存数据
     */
    public LockServiceItem deserialize(@Nonnull JsonNode parentNode){
        JsonNode lockServiceItemNode = parentNode.get("lockServiceItem");
        String beType = lockServiceItemNode.get("lockType").asText();
        List<GroupDataIdsPair> baseLocks = readLocks(lockServiceItemNode,"baseLocks");
        List<GroupDataIdsPair> currentLocks = readLocks(lockServiceItemNode,"currentLocks");
        //仅原子调用时存在LockServiceItem嵌套，无需处理upper
        return new LockServiceItem(beType,baseLocks,currentLocks);
    }

    private void serializeGroupIdPairs(ObjectNode lockServiceItemNode,String propertyName, List<GroupDataIdsPair> locks){
        if(locks!=null && !locks.isEmpty()){
            ArrayNode arrayNode = lockServiceItemNode.putArray(propertyName);
            for (GroupDataIdsPair pair: locks) {
                ObjectNode pairNode = arrayNode.addObject();
                pairNode.put("groupId",pair.getGroupId());
                pairNode.putPOJO("dataIds", pair.getDataIds());
            }
        }
    }

    private List<GroupDataIdsPair> readLocks(JsonNode lockServiceItemNode,String propertyName) {
        JsonNode locksNode = lockServiceItemNode.get(propertyName);

        if (locksNode == null || !locksNode.isArray())
            return null;

        List<GroupDataIdsPair> pairs = new ArrayList<>();
        ArrayNode locksArrayNode = (ArrayNode) locksNode;
        for (JsonNode jsonNode : locksArrayNode) {
            GroupDataIdsPair pair = new GroupDataIdsPair();
            pairs.add(pair);

            String groupId = null;
            JsonNode groupIdNode =  jsonNode.get("groupId");
            if(!groupIdNode.isNull()){
                groupId = jsonNode.get("groupId").asText();
            }

            pair.setGroupId(groupId);
            ArrayNode arrayNode = (ArrayNode) jsonNode.get("dataIds");
            if (arrayNode != null && !arrayNode.isEmpty()) {
                arrayNode.forEach(node -> {
                    pair.getDataIds().add(node.asText());
                });
            }
        }
        return pairs;
    }
}
