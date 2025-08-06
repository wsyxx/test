package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.api.BefRtBeanUtil;
import com.inspur.edp.bef.api.be.BufferClearingType;
import com.inspur.edp.bef.core.buffer.BEBufferManager;
import com.inspur.edp.bef.core.lcp.CoreLcpFactory;
import com.inspur.edp.bef.core.lcp.StandardLcp;
import com.inspur.edp.bef.core.lock.LockServiceItem;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.cef.api.buffer.ICefBuffer;
import com.inspur.edp.cef.api.session.ICefSession;
import com.inspur.edp.cef.api.session.ICefSessionItem;
import com.inspur.edp.cef.core.buffer.base.CefBuffer;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.spi.session.SessionItemSerializer;
import com.inspur.edp.cef.spi.session.DeserializationContext;
import com.inspur.edp.cef.spi.session.SessionItemSerializerRegistry;
import io.iec.edp.caf.commons.utils.InvokeService;
import lombok.SneakyThrows;

import java.util.*;
import java.util.stream.Collectors;

/**
 * {@link BEFuncSessionBase}类型的序列化器
 */
public class BEFuncSessionBaseSerializer implements SessionItemSerializer {
    /**
     * 序列化接口
     *
     * @param sessionItemNode 待写入的Json节点
     * @param item            待序列化的对象
     */
    @Override
    public void serialize(ObjectNode sessionItemNode, ICefSessionItem item) {
        BEFuncSessionBase sessionItem = (BEFuncSessionBase) item;
        sessionItemNode.put("configId", sessionItem.getConfigId());
        sessionItemNode.put("basicConfigId", sessionItem.getBasicConfigId());
        //TODO beManager，看代码属性会在创建时赋值，所以暂时不序列化
        sessionItemNode.put("innerBufferClearingType", sessionItem.getInnerBufferClearingType().getValue());

        //锁对象，序列化时打断父子关系，需要在反序列化时还原回来
        LockServiceItemSerializer serializer = new LockServiceItemSerializer();
        serializer.serialize(sessionItemNode,((BEFuncSessionBase) item).getLockServiceItem());

        if(sessionItem.getBEManager().hasChanges() || !sessionItem.getChanges().isEmpty()) {
            //序列化buffers缓存数据
            BufferSerializer bufferSerializer = new BufferSerializer();
            bufferSerializer.serialize(sessionItemNode, sessionItem);

            //序列化 changes 变更集数据
            ChangesetSerializer changesetSerializer = new ChangesetSerializer();
            changesetSerializer.serialize(sessionItemNode, sessionItem);
        }

        //Variables

        HashMap<String,Object> variables = this.getVariableMap(sessionItem);
        VariableSerializer variableSerializer = new VariableSerializer();
        String varJson = variableSerializer.serialize(variables);

        sessionItemNode.putPOJO("variables",varJson);

        //序列化仓储变量列表
        sessionItemNode.putPOJO("repoVariables",sessionItem.getRepositoryVariables());
    }

    @SneakyThrows
    @Override
    /**
     * 反序列化
     * @param sessionItemNode
     * @param deserializationContext
     * @return
     */
    public ICefSessionItem deserialize(String key, JsonNode sessionItemNode, DeserializationContext deserializationContext){
        FuncSession funcSession = (FuncSession) deserializationContext.getAttribute("funcSession");
        FuncSession.SessionItemMap sessionItemMap = (FuncSession.SessionItemMap)deserializationContext.getAttribute("sessionItemMap");

        String configId = sessionItemNode.get("configId").asText();
        String basicConfigId = sessionItemNode.get("basicConfigId").asText();

        //创建SessionItem对象
        BEFuncSessionBase sessionItem = this.buildSessionItem(funcSession,configId);
        //此处需要提前加入Map，因为后面反序列化Data时BEManager内部需要访问SessionItem
        sessionItemMap.put(key, sessionItem);

        Integer bufferClearingTypeIntValue = sessionItemNode.get("innerBufferClearingType").asInt();
        BufferClearingType bufferClearingType = BufferClearingType.values()[bufferClearingTypeIntValue];
        sessionItem.setInnerBufferClearingType(bufferClearingType);


        if(sessionItem.findLockServiceItem(basicConfigId) == null){
            //锁对象
            LockServiceItemSerializer serializer = new LockServiceItemSerializer();
            LockServiceItem lockServiceItem = serializer.deserialize(sessionItemNode);
            sessionItem.setLockServiceItem(lockServiceItem);
        }


        //序列化仓储变量列表
        JsonNode repoVariableNode = sessionItemNode.get("repoVariables");
        readRepoVariables(repoVariableNode,sessionItem);

        //序列化buffers缓存数据
        BufferSerializer bufferSerializer = new BufferSerializer();
        bufferSerializer.deserialize(sessionItemNode,sessionItem);

        //序列化 changes 变更集数据
        ChangesetSerializer changesetSerializer = new ChangesetSerializer();
        changesetSerializer.deserialize(sessionItemNode,sessionItem);
        compensateBEFuncSessionBase(sessionItem);

//        JsonNode variablesJsonNode = sessionItemNode.get("variables");
        VariableSerializer variableSerializer = new VariableSerializer();
        HashMap<String, Object> variables = variableSerializer.deserialize(sessionItemNode);
        this.setSessionItemVariables(sessionItem,variables);
        return sessionItem;
    }


    /**
     * 补偿设置BEFuncSessionBase
     * @param sessionItem
     */
    @SneakyThrows
    private void compensateBEFuncSessionBase(BEFuncSessionBase sessionItem){
        //还原RootEntities（直接调用后端Save时，sessionItem.getBizEntityCacheManager().getAllEntities无数据会导致保存不成功）
        List<String> ids = new ArrayList<>();
        ids.addAll(sessionItem.getChanges().keySet());
        ids.addAll(sessionItem.getBuffers().keySet());
        // 使用 Stream 去重
        ids = ids.stream().distinct().collect(Collectors.toList());
        //构造所有的BusinessEntity
        sessionItem.getBizEntityCacheManager().getEntities(ids);
    }

    /**
     * 从sessionItem中获取全部变量信息
     * @param sessionItem
     * @return
     */
    private HashMap<String,Object> getVariableMap(BEFuncSessionBase sessionItem){
        if(sessionItem.getVariableBuffers() == null || sessionItem.getVariableBuffers().isEmpty())
            return null;
        //变量貌似都在第一层数据中
        ICefBuffer cefBuffer = sessionItem.getVariableBuffers().get(0);
        if(cefBuffer==null || cefBuffer.getData()==null)
            return null;
        ICefData data = cefBuffer.getData();
        HashMap<String,Object> variables = new HashMap();
        data.getPropertyNames().stream().forEach(propertyName->{
            variables.put(propertyName,data.getValue(propertyName));
        });
        return variables;
    }


    private BEFuncSessionBase buildSessionItem(ICefSession session, String configId) {
        StandardLcp lcp = (StandardLcp) ((CoreLcpFactory) BefRtBeanUtil.getLcpFactory())
                .recoverLcp(configId);
        lcp.setCurrentSession((FuncSession) session);
        return lcp.createSessionItem((FuncSession) session);
    }

    private void readRepoVariables(JsonNode repoVariableNode, BEFuncSessionBase sessionItem){
        if(repoVariableNode!=null && !repoVariableNode.isNull()) {
            Iterator<Map.Entry<String, JsonNode>> fields = repoVariableNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String key = entry.getKey();
                String value = entry.getValue().asText();
                sessionItem.getRepositoryVariables().put(key,value);
            }
        }
    }

    private void readVariables(JsonNode variableNode, Map<String, Object> resultMap){
        if(variableNode!=null && !variableNode.isNull()) {
            Iterator<Map.Entry<String, JsonNode>> fields = variableNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String key = field.getKey();
                JsonNode value = field.getValue();

                if (value.isObject()) {
                    Map<String, Object> nestedMap = new HashMap<>();
                    readVariables(value, nestedMap);
                    resultMap.put(key, nestedMap);
                } else if (value.isArray()) {
                    // 处理数组类型
                    // 这里可以根据需要进一步处理数组
                    resultMap.put(key, value);
                }else if(value.isNull()){
                    resultMap.put(key, null);
                }
                else {
                    resultMap.put(key, getValue(value));
                }
            }
        }
    }

    private Object getValue(JsonNode value) {
        if (value.isTextual()) {
            return value.asText();
        } else if (value.isInt()) {
            return value.asInt();
        } else if (value.isLong()) {
            return value.asLong();
        } else if (value.isDouble()) {
            return value.asDouble();
        } else if (value.isBoolean()) {
            return value.asBoolean();
        } else {
            return value.toString();
        }
    }
    private void setSessionItemVariables(BEFuncSessionBase sessionItem, HashMap<String,Object> variables){
        if(variables == null || variables.isEmpty())
            return;
        //变量貌似都在第一层数据中
        if(sessionItem.getVariableBuffers().get(0) == null){
            sessionItem.getVarBufferManager().initBuffer();
        }
        ICefData data = sessionItem.getVariableBuffers().get(0).getData();
        for (Map.Entry<String,Object> entry: variables.entrySet()){
            data.setValue(entry.getKey(),entry.getValue());
        }
    }
}
