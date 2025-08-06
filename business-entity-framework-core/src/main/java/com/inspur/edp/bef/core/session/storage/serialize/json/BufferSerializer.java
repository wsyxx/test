package com.inspur.edp.bef.core.session.storage.serialize.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.bef.api.be.IBEManager;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.bef.core.be.BEManager;
import com.inspur.edp.bef.core.be.BeBufferChangeManager;
import com.inspur.edp.bef.core.be.BusinessEntity;
import com.inspur.edp.bef.core.buffer.BEBufferManager;
import com.inspur.edp.bef.core.changeset.BEChangesetManager;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.cef.api.buffer.ICefBuffer;
import com.inspur.edp.cef.api.dataType.entity.ICefRootEntity;
import com.inspur.edp.cef.api.manager.serialize.CefSerializeContext;
import com.inspur.edp.cef.entity.accessor.base.IAccessor;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.spi.session.SessionItemSerializer;
import com.inspur.edp.cef.spi.session.SessionItemSerializerRegistry;
import io.iec.edp.caf.commons.utils.InvokeService;
import io.iec.edp.caf.commons.utils.StringUtils;
import lombok.SneakyThrows;

import javax.annotation.Nonnull;
import java.util.*;

/**
 * Buffer序列化器
 */
public class BufferSerializer {
    /**
     * 序列化 Transaction 级别的缓存数据
     * @param sessionItemNode
     * @param sessionItem
     * {
     *     buffers:[
     *        {
     *            id: "dataId",
     *            data: "序列化后的数据字符串"
     *        }
     *     ]
     * }
     */
    public void serialize(@Nonnull ObjectNode sessionItemNode, @Nonnull BEFuncSessionBase sessionItem){
        Map<String, Map<Integer, ICefBuffer>> buffers = sessionItem.getBuffers();
        if(buffers==null || buffers.isEmpty())
            return;

        ArrayNode buffersNode = sessionItemNode.putArray("buffers");
        Integer levelOfTransaction = BEBufferManager.LEVEL_TRANSACTION;
        ArrayList<ICefRootEntity> allEntities = sessionItem.getBizEntityCacheManager().getAllEntities();
        // 创建一个有序的 Map，根据 allEntities 的顺序进行排序
        Map<String, Map<Integer, ICefBuffer>> sortedBuffers = new LinkedHashMap<>();
        for (ICefRootEntity entity : allEntities) {
            String entityId = entity.getID();
            if (buffers.containsKey(entityId)) {
                sortedBuffers.put(entityId, buffers.get(entityId));
            }
        }
        for (Map.Entry<String, Map<Integer, ICefBuffer>> entry: sortedBuffers.entrySet()) {
            //仅序列化TransactionalData
            if(entry.getValue()==null || !entry.getValue().containsKey(levelOfTransaction)){
                continue;
            }
            ObjectNode bufferNode = buffersNode.addObject();
            bufferNode.put("id",entry.getKey());

            ICefBuffer iCefBuffer = entry.getValue().get(levelOfTransaction);
            IAccessor accessor = iCefBuffer.getData();

            //数据不为空时，调用BEManager的序列化方法进行序列化，并将数据添加到数组中
            if(accessor!=null) {
                CefSerializeContext cefSerializeContext = new CefSerializeContext();
                cefSerializeContext.setEnableStdTimeFormat(true);
                cefSerializeContext.setBigNumber(true);
                cefSerializeContext.setRestoreOrSaveSession(true);
                bufferNode.put("data",((BEManager)sessionItem.getBEManager()).serializeData((IEntityData) accessor, cefSerializeContext));
            }
        }
    }


    /**
     * 序列化 Transaction 级别的缓存数据
     * @param sessionItemNode
     * @param sessionItem
     */
    @SneakyThrows
    public void deserialize(@Nonnull JsonNode sessionItemNode, @Nonnull BEFuncSessionBase sessionItem){

        ArrayNode buffersNode = (ArrayNode) sessionItemNode.get("buffers");
        if(buffersNode==null || buffersNode.isNull()) {
            return;
        }

        //循环
        List<String> ids = new ArrayList<>();
        List<IEntityData> transactionalDatas = new ArrayList<>();
        buffersNode.forEach(bufferNode-> {
            if(bufferNode==null || buffersNode.isNull())
                return;

            //读取每一行数据
            String dataId = bufferNode.get("id").asText();
            ids.add(dataId);
            JsonNode dataNode = bufferNode.get("data");
            if(dataNode==null || dataNode.isNull()) {
                return;
            }
            String jsonData = dataNode.asText();
            if (!StringUtils.isEmpty(jsonData)) {
                CefSerializeContext cefSerializeContext = new CefSerializeContext();
                cefSerializeContext.setBigNumber(true);
                cefSerializeContext.setRestoreOrSaveSession(true);
                IEntityData data =  ((BEManager)sessionItem.getBEManager()).deSerializeAccessorData(jsonData, cefSerializeContext);
                if (data != null) {
                    transactionalDatas.add(data);
                }
            }
        });

        //如果数据列表不为空，则获取original Data
        if (!ids.isEmpty()) {
            //用数据库的检索，有些框架的动作不会被执行到。
            List<IEntityData> datas = sessionItem.getBEManager().getRepository().retrieve(ids);
            //新增数据时，retrieve的数据为null
            if(datas!=null) {
                for (IEntityData data : datas) {
                    BusinessEntity businessEntity = ((BusinessEntity) sessionItem.getBizEntityCacheManager().getEntity(data.getID()));
                    businessEntity.loadData(data);
                    businessEntity.afterLoadingDeterminate();

                    //判断事务data中没有当前数据，表名上个请求中已删除当前数据，需要设置currentData和transactionData为null
                    if(transactionalDatas.stream().filter(item -> item.getID().equals(data.getID())).count() == 0){
                        businessEntity.getBEContext().setCurrentData(null);
                        businessEntity.getBEContext().setTransactionData(null);
                        sessionItem.getBufferChangeManager().addBufferByLevel(data.getID(), null, BEBufferManager.LEVEL_TRANSACTION, false);
                        sessionItem.getBufferChangeManager().addBufferByLevel(data.getID(), null, BEBufferManager.LEVEL_CURRENT, false);
                    }
                }
            }
        }
        //将TransactionalData设置到Transaction、current层级
        for (IEntityData data : transactionalDatas) {
            sessionItem.getBufferChangeManager().addBufferByLevel(data, BEBufferManager.LEVEL_TRANSACTION, false);

            IEntityData currentData =  (IEntityData) data.copy();
            //需要使用buffer中的数据给BEContext的data赋值，因为data在buffer中可能会被包装成新的Acc对象，而startChangeListener使用的是BEContext的，当Modify时，会使用buffer中
            //的替换BEContext的data，这时候就会丢失event事件
            sessionItem.getBufferChangeManager().addBufferByLevel(currentData, BEBufferManager.LEVEL_CURRENT, false);
            BusinessEntity businessEntity = ((BusinessEntity) sessionItem.getBizEntityCacheManager().getEntity(data.getID()));

            businessEntity.getBEContext().setCurrentData(sessionItem.getBufferChangeManager().getCurrentData(data.getID()));
            businessEntity.getBEContext().setTransactionData(sessionItem.getBufferChangeManager().getTransactionData(data.getID()));
            //注册变更事件，setValue时触发，将联动计算中的setValue值更新到监听变更listenerChange中，将监听变更合并到内部变更，返回给前端
            ((BusinessEntity) sessionItem.getBizEntityCacheManager().getEntity(data.getID())).getBEContext().startChangeListener();
        }
    }
}
