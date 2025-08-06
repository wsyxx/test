package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.core.action.modify.ModifyAction;
import com.inspur.edp.bef.core.be.BEManagerContext;
import com.inspur.edp.bef.core.buffer.BEBufferManager;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.cef.api.manager.serialize.CefSerializeContext;
import com.inspur.edp.cef.entity.changeset.AddChangeDetail;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.entity.IEntityData;
import io.iec.edp.caf.commons.utils.StringUtils;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

/**
 * 变更集序列化器
 */
public class ChangesetSerializer {
    /**
     * 序列化 Transaction 级别的缓存数据
     * @param sessionItemNode
     * @param sessionItem
     * {
     *     changesets:[
     *        {
     *            dataId: "dataId",
     *            details: [
     *              {
     *                  level: 0,
     *                  detail: "序列化后的内容"
     *              },
     *              {
     *                  level: 1,
     *                  detail: "序列化后的内容"
     *              }
     *            ]
     *        }
     *     ]
     * }
     */
    public void serialize(@Nonnull ObjectNode sessionItemNode, @Nonnull BEFuncSessionBase sessionItem){
        Map<String, Map<Integer, IChangeDetail>> changes = sessionItem.getChanges();
        if(changes==null || changes.isEmpty())
            return;

        ArrayNode changesetsNode = sessionItemNode.putArray("changesets");
        for (String dataId: changes.keySet()) {
            Map<Integer, IChangeDetail> changeDetails = changes.get(dataId);
            if(changeDetails==null || changeDetails.isEmpty())
                continue;
            //每个dataId数据，一个Node节点
            ObjectNode dataChangeNode = changesetsNode.addObject();
            dataChangeNode.put("dataId",dataId);
            //每条数据对应一个变更集详情
            ArrayNode detailsNode = dataChangeNode.putArray("details");
            for (Map.Entry<Integer, IChangeDetail> entry :changeDetails.entrySet()) {
                if(entry.getValue()==null)
                    continue;
                ObjectNode changeDetailNode = detailsNode.addObject();
                changeDetailNode.put("level",entry.getKey());
                //序列化变更集，添加到detail属性中
                if(entry.getValue() instanceof AddChangeDetail) {
                    //如果为新增变更集，则不序列化Data
                    AddChangeDetail addChangeDetail = (AddChangeDetail)entry.getValue();
                    IEntityData data = addChangeDetail.getEntityData();
                    addChangeDetail.setEntityData(null);
                    changeDetailNode.put("detail", sessionItem.getBEManager().serializeChange(entry.getValue(),getSerializeContext()));
                    addChangeDetail.setEntityData(data);
                }else {
                    changeDetailNode.put("detail", sessionItem.getBEManager().serializeChange(entry.getValue(),getSerializeContext()));
                }
            }
        }
    }

    /**
     * 反序列化 Transaction 级别的缓存数据
     * @param sessionItemNode
     * @param sessionItem
     */
    public void deserialize(@Nonnull JsonNode sessionItemNode, @Nonnull BEFuncSessionBase sessionItem){
        JsonNode jsonNode = sessionItemNode.get("changesets");
        if(jsonNode==null || jsonNode.isNull()) {
            return;
        }

        ArrayNode changesetsNode = (ArrayNode) sessionItemNode.get("changesets");
        Map<String, Map<Integer, IChangeDetail>> changes = new HashMap<>();
        changesetsNode.forEach(changesetNode-> {
            //读取每一行数据
            String dataId = changesetNode.get("dataId").asText();
            if(!changes.containsKey(dataId)){
                changes.put(dataId,new java.util.LinkedHashMap<>());
            }
            Map<Integer, IChangeDetail> changeDetails = changes.get(dataId);
            JsonNode detailsNode = changesetNode.get("details");
            if(detailsNode==null || !detailsNode.isArray())
                return;

            ArrayNode changeDetailsNode = (ArrayNode)detailsNode;
            changeDetailsNode.forEach(detailNode ->{
                Integer level = detailNode.get("level").asInt();
                String jsonData = detailNode.get("detail").asText();
                if(!StringUtils.isEmpty(jsonData)) {
                    IChangeDetail changeDetail = sessionItem.getBEManager().deserializeChange(jsonData,getSerializeContext());

                    if(changeDetail!=null) {
                        changeDetails.put(level,changeDetail);
                        //将entityData与变更集关联起来
                        if(changeDetail instanceof AddChangeDetail && sessionItem.getBuffers().containsKey(dataId)) {
                            ((AddChangeDetail) changeDetail).setEntityData((IEntityData) sessionItem.getBuffers().get(dataId).get(BEBufferManager.LEVEL_TRANSACTION).getData());
                        }
                    }
                }
            });
        });
        //将变更集合并直接至sessionItem
        sessionItem.getChanges().putAll(changes);
    }

    private CefSerializeContext getSerializeContext(){
        CefSerializeContext context = new CefSerializeContext();
        context.setEnableStdTimeFormat(true);
        context.setBigNumber(true);
        context.setRestoreOrSaveSession(true);
        return context;
    }
}
