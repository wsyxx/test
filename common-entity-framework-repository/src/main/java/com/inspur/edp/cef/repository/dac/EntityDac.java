/*
 *    Copyright © OpenAtom Foundation.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.inspur.edp.cef.repository.dac;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.authority.AuthorityInfo;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbType;
import com.inspur.edp.cef.api.repository.RefColumnInfo;
import com.inspur.edp.cef.api.repository.TableNameRefContext;
import com.inspur.edp.cef.api.repository.adaptor.IRepositoryAdaptor;
import com.inspur.edp.cef.entity.UQConstraintMediate;
import com.inspur.edp.cef.entity.changeset.AddChangeDetail;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.changeset.ModifyChangeDetail;
import com.inspur.edp.cef.entity.changeset.Tuple;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.NodeSortInfo;
import com.inspur.edp.cef.entity.condition.RetrieveFilter;
import com.inspur.edp.cef.entity.condition.SortCondition;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.cef.entity.entity.IChildEntityData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.entity.IEntityDataCollection;
import com.inspur.edp.cef.entity.repository.DataSaveParameter;
import com.inspur.edp.cef.entity.repository.DataSaveResult;
import com.inspur.edp.cef.repository.adaptor.EntityRelationalAdaptor;
import com.inspur.edp.cef.repository.assembler.AbstractDataAdapterExtendInfo;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.CefRunTimeException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import io.iec.edp.caf.databaseobject.api.entity.TempTableContext;
import org.redisson.misc.Hash;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public abstract class EntityDac extends BaseRepositoryDac {

    private static List<ChildEntityDac> defaultChildDacList = new ArrayList<>();
    private Object lockObj = new Object();
    private volatile HashMap<String, ChildEntityDac> childDacCollection;

    /**
     * BE上是否启用数据缓存
     * 此属性未实际起作用
     * @return
     */
    @Deprecated
    protected boolean getUseDataCache() {
        return false;
    }

    ///#endregion

    protected String getCacheConfigID() {
        return "";
    }

    public EntityRelationalAdaptor getEntityAdaptor() {
        return (EntityRelationalAdaptor) getAdaptor();
    }

    public final List<IEntityData> query(EntityFilter filter, ArrayList<AuthorityInfo> authorities) {
        if (this instanceof ChildEntityDac) {//子表查询，不带权限
            authorities = null;
        }
        return getEntityAdaptor().query(filter, authorities);
    }

    public final List<ChildEntityDac> innerGetChildDacList() {
        //对于解析,getChildDacList是成员变量存储，同一个对象内，多次调用是共享的（生成应该也是，待确认）
        List<ChildEntityDac> childs = getChildDacList();
        //没有子表的时候会返回null。
        if (childs == null)
            return new ArrayList<>();

        return childs;
    }

    /**
     * 子表添加扩展字段信息
     * @param child
     */
    private void initChildExtendInfo(ChildEntityDac child) {
        if (extendInfos == null || extendInfos.size() < 1)
            return;
        String childNodeCode = child.getNodeCode();
        for (AbstractDataAdapterExtendInfo extendInfo : extendInfos) {
            if (extendInfo.getChildExtendInfos().containsKey(childNodeCode))
                child.extendInfos.add(extendInfo.getChildExtendInfos().get(childNodeCode));
        }
    }

    public final ChildEntityDac getChildEntityDac(String nodeCode) {
        initChildDacCollection();

        if (childDacCollection.containsKey(nodeCode)) {
            return childDacCollection.get(nodeCode);
        }
        throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5004, false, nodeCode);
    }

    public final List<ChildEntityDac> getChildEntityDac() {
        initChildDacCollection();
        return childDacCollection.values().stream().collect(Collectors.toList());
    }

    /**
     * 初始化子表集合（含扩展信息）
     */
    private void initChildDacCollection(){
        if (childDacCollection == null) {
            synchronized (lockObj){
                if(childDacCollection == null){
                    List<ChildEntityDac> childs = innerGetChildDacList();
                    List<ChildEntityDac> childsClone = new ArrayList<>(childs);

                    Map<String, Object> pars = getPars();
                    //多次重复调用，对于扩展的，有可能会重复添加
                    for (ChildEntityDac child : childsClone) {
                        if (pars != null){
                            child.initParams(pars);
                        }
                        initChildExtendInfo(child);
                    }
                    //添加扩展子表信息
                    if (extendInfos != null) {
                        for (AbstractDataAdapterExtendInfo extendInfo : extendInfos) {
                            Map<String, ChildEntityDac> extChilds = extendInfo.getChildDacList(this);
                            if (extChilds == null) {
                                continue;
                            }
                            extChilds.forEach((key, value) -> value.initParams(getPars()));
                            for(ChildEntityDac c : extChilds.values()){
                                //避免多次调用，重复添加
                                if(!childsClone.contains(c)){
                                    childsClone.add(c);
                                }
                            }
                        }
                    }

                    childDacCollection = new HashMap<>();
                    for (ChildEntityDac child : childsClone) {
                        childDacCollection.put(child.getNodeCode(), child);
                    }
                }
            }
        }
    }

    public com.inspur.edp.cef.entity.entity.ICefData createInstance() {
        return null;
    }

    /**
     * 获取ChildDac列表，默认为空列表，在实现类中提供具体的列表
     * 实现类在Engine中提供
     * @return
     */
    protected List<ChildEntityDac> getChildDacList() {
        return new ArrayList<>();
    }

    public abstract String getNodeCode();


    ///#region retrieve


    protected final void mergeChildDatas(String nodeCode, List<IEntityData> currentDatas, Map<String, List<IChildEntityData>> childDatas) {
        DataValidator.checkForNullReference(childDatas, "childDatas");
        for (IEntityData currentData : currentDatas) {
            List<IChildEntityData> childData = childDatas.get(currentData.getID());
            if (childData == null)
                continue;
            mergeChildData(currentData, nodeCode, childData);
        }
    }

    protected final void mergeChildData(IEntityData data, String childNodeCode, List<IChildEntityData> childData) {

        data.mergeChildData(childNodeCode, convertToEntityDataList(childData));
    }

    protected ArrayList<IEntityData> convertToEntityDataList(List<IChildEntityData> childDatas) {
        if (childDatas == null)
            return null;
        ArrayList<IEntityData> datas = new ArrayList<IEntityData>();
        for (IChildEntityData childData : childDatas) {
            datas.add(childData);
        }
        return datas;
    }

    /**
     * 获取指定节点的排序条件
     * @param nodeCode
     * @param retrieveFilter
     * @return
     */
    protected ArrayList<SortCondition> getNodeSortConditions(String nodeCode, RetrieveFilter retrieveFilter) {
        ArrayList<SortCondition> nodeSortConditions = null;
        if (retrieveFilter == null || retrieveFilter.getNodeFilters() == null || retrieveFilter.getNodeFilters().size() == 0) {
            return nodeSortConditions;
        }
        Iterator iter = retrieveFilter.getNodeFilters().entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry entry = (Map.Entry) iter.next();
            //兼容key为null的异常场景，并将其从map中移除
            Object objKey = entry.getKey();
            if(objKey == null){
                iter.remove();
                continue;
            }
            String key = objKey.toString();
            if(nodeCode.equals(key)){
                return retrieveFilter.getNodeFilters().get(key).getSortConditions();
            }
        }
        return null;
    }

    public final DataSaveResult delete(String id, DataSaveParameter par) throws SQLException {
        DataValidator.checkForEmptyString(id, "id");
        DataSaveResult result = new DataSaveResult();
        List<String> dataIds = new ArrayList<>();
        dataIds.add(id);
        deleteChildren(dataIds);
        result.setAffectedRowCount(getEntityAdaptor().delete(id, par));
        return result;
    }

    public final void generateTable() {
        getEntityAdaptor().generateTable();
    }

    public TempTableContext createTempTable() {
        return getEntityAdaptor().createTempTable();
    }

    public void dropTempTable(TempTableContext tempTableContext) {
        getEntityAdaptor().dropTempTable(tempTableContext);
    }

    public final void dropTable() {
        getEntityAdaptor().dropTable();
    }

    public final void checkUniqueness(ArrayList<UQConstraintMediate> constraintMediates) {
        checkUniqueness(constraintMediates, true);
    }

    public final void checkUniqueness(ArrayList<UQConstraintMediate> constraintMediates, boolean throwEx) {
        getEntityAdaptor().checkUniqueness(constraintMediates, throwEx);
    }


    public final void delete(List<String> ids, DataSaveParameter par) throws SQLException {
        deleteChildren(ids);
        getEntityAdaptor().delete(ids, par);
    }

    public void deleteChildren(List<String> dataIds) throws SQLException {
        List<ChildEntityDac> childDacList = getChildEntityDac();
        if (childDacList != null && childDacList.size()>0) {
            for (ChildEntityDac childDac : childDacList) {
                childDac.deleteByParent(dataIds);
            }
        }
    }

    ///#endregion

    public final void save(IChangeDetail[] changes) throws SQLException {
        DataValidator.checkForNullReference(changes, "changes");
        try (DacSaveContext ctx = new DacSaveContext(getDbType(),true)) {
            for (IChangeDetail change : changes) {
                saveCore(change, DataSaveParameter.Empty, ctx);
            }
            ctx.getJDBCExecutor().flushBatch();
        } catch (Exception e) {
            throw new CefRunTimeException(e);
        }
    }



    public List<DataSaveResult> save(List<Tuple<IChangeDetail, DataSaveParameter>> changes) throws SQLException {
        Objects.requireNonNull(changes, "changes");

        List<DataSaveResult> rez = new ArrayList<>(changes.size());
        try (DacSaveContext ctx = new DacSaveContext(getDbType(),true)) {
            for (Tuple<IChangeDetail, DataSaveParameter> tuple : changes) {
                rez.add(saveCore(tuple.getItem1(), tuple.getItem2(), ctx));
            }
            ctx.getJDBCExecutor().flushBatch();
        } catch (Exception e) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5009, e);
        }
        return rez;
    }

    public DataSaveResult add(IEntityData entityData) throws SQLException {
        Objects.requireNonNull(entityData, "entityData");
        //String update XXX set a = ?0, b= ?1 where id = ?? and filter=??
        DataSaveResult rez = new DataSaveResult();
        try (DacSaveContext ctx = new DacSaveContext(getDbType(),true)) {
            insert(entityData, DataSaveParameter.Empty, ctx);
            ctx.getJDBCExecutor().flushBatch();
        } catch (Exception e) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5009, e);
        }
        return rez;
    }

    /**
     * 更新实体数据
     * @param entityData
     * @return
     * @throws SQLException
     */
    public DataSaveResult update(IEntityData entityData, IEntityData originData) throws SQLException {
        Objects.requireNonNull(entityData, "entityData");
        //String update XXX set a = ?0, b= ?1 where id = ?? and filter=??
        DataSaveResult rez = new DataSaveResult();
        try (DacSaveContext ctx = new DacSaveContext(getDbType(),true)) {
            modify(entityData, originData, DataSaveParameter.Empty, ctx);
            ctx.getJDBCExecutor().flushBatch();
        } catch (Exception e) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5009, e);
        }
        return rez;
    }

    DataSaveResult saveCore(IChangeDetail change, DataSaveParameter par, DacSaveContext ctx)
            throws SQLException {
        switch (change.getChangeType()) {
            case Added:
                return insert(((AddChangeDetail) change).getEntityData(), par, ctx);
            case Deleted:
                return delete(change.getDataID(), par);
            case Modify:
                return modify((ModifyChangeDetail) change, par, ctx);
            default:
                throw new UnsupportedOperationException();
        }
    }

    public DataSaveResult insert(IEntityData data, DataSaveParameter par, DacSaveContext ctx)
            throws SQLException {
        DataSaveResult result = new DataSaveResult();
        if (this instanceof MainEntityDac) {//只有主表走这个
            ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName());
        }
        result.setAffectedRowCount(getEntityAdaptor().insert(data, par, ctx));
        Map<String, IEntityDataCollection> childs = data.getChilds();
        if (childs == null || childs.isEmpty()) {
            return result;
        }

        List<ChildEntityDac> childDacList = getChildEntityDac();
        for (ChildEntityDac childDac : childDacList) {
            ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName(), childDac.getEntityAdaptor().innerGetTableName());
            if (childs.containsKey(childDac.getNodeCode()) == false)
                continue;
            IEntityDataCollection childDatas = childs.get(childDac.getNodeCode());
            if (childDatas == null)
                continue;


            for (IEntityData childData : childDatas) {
                DataSaveResult childResult = childDac.insert(childData, par, ctx);
                result.addChildResult(childDac.getNodeCode(), childData.getID(), childResult);
            }
        }
        return result;
    }

    /**
     * 根据变更集修改数据
     */
    public DataSaveResult modify(ModifyChangeDetail change, DataSaveParameter par,
                                 DacSaveContext ctx) throws SQLException {
        DataSaveResult result = new DataSaveResult();
        //仅主表时执行此操作
        if (this instanceof MainEntityDac) {
            ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName());
        }
        //如果当前表存在子表变更，获取子级dac执行保存
        if (change.getChildChanges() != null && change.getChildChanges().size()>0) {
            //循环处理不同子表的表更
            List<ChildEntityDac> childDacList = getChildEntityDac();
            for (ChildEntityDac childDac : childDacList) {
                ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName(), childDac.getEntityAdaptor().innerGetTableName());
                Map<String, IChangeDetail> childChanges = change.getChildChanges().get(childDac.getNodeCode());
                if (childChanges == null)
                    continue;
                for (IChangeDetail childChange : childChanges.values()) {
                    DataSaveResult childResult = childDac.saveCore(childChange, par, ctx);
                    result.addChildResult(childDac.getNodeCode(), childChange.getDataID(),
                            childResult);
                }
            }
        }
        //修改当前实体，返回受影响的行数
        int rowCount = getEntityAdaptor().modify(change, par, ctx);
        result.setAffectedRowCount(rowCount);
        return result;
    }


    public DataSaveResult modify(IEntityData data, IEntityData originData, DataSaveParameter par, DacSaveContext ctx)
            throws SQLException {
        DataSaveResult result = new DataSaveResult();
        if (this instanceof MainEntityDac) {//只有主表走这个
            ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName());
        }
        result.setAffectedRowCount(getEntityAdaptor().modify(data, par, ctx));
        Map<String, IEntityDataCollection> childs = data.getChilds();
//        if (childs == null || childs.isEmpty()) {
//            return result;
//        }

        //如果当前表存在子表数据，获取子级dac执行保存
        //循环处理不同子表的表更
        List<ChildEntityDac> childDacList = getChildEntityDac();
        for (ChildEntityDac childDac : childDacList) {
            ctx.addNodeInfo(this.getEntityAdaptor().innerGetTableName(), childDac.getEntityAdaptor().innerGetTableName());
            HashMap<String, List<IEntityData>> persisDatas = getPersistenceDatas(data, originData, childDac.getNodeCode());
            List<IEntityData> addDatas = persisDatas.get("insert");
            if(addDatas != null && addDatas.size() >0){
                for (IEntityData addData : addDatas){
                    childDac.insert(addData, par, ctx);
                }
            }

            List<IEntityData> modifyDatas = persisDatas.get("modify");
            if(modifyDatas != null && modifyDatas.size() > 0){
                for (IEntityData modifyData : modifyDatas){
                    childDac.modify(modifyData, originData.getChilds().get(childDac.getNodeCode()).tryGet(modifyData.getID()),par, ctx);
                }
            }

            List<IEntityData> deleteDatas = persisDatas.get("delete");
            if(deleteDatas != null && deleteDatas.size() > 0){
                for (IEntityData deleteData : deleteDatas){
                    childDac.delete(deleteData.getID(), par);
                }
            }

        }
//        //修改当前实体，返回受影响的行数
//        int rowCount = getEntityAdaptor().modify(change, par, ctx);
//        result.setAffectedRowCount(rowCount);
        return result;
    }


    /**
     * 获取要持久化的子表数据
     *
     * @param data
     * @param originData
     * @param childCode
     * @return
     */
    private HashMap<String, List<IEntityData>> getPersistenceDatas(IEntityData data, IEntityData originData, String childCode){
        String persistenceType = "modify";
        HashMap<String, List<IEntityData>> hashMap = new HashMap<>();
        IEntityDataCollection originChildCollection = originData.getChilds().get(childCode);
        IEntityDataCollection currentChildCollection = data.getChilds().get(childCode);
        //源数据不存在子表，则全是新增数据
        if(originChildCollection ==  null || originChildCollection.size() == 0){
            if(currentChildCollection != null && currentChildCollection.size() > 0){
                hashMap.put("insert", currentChildCollection.stream().collect(Collectors.toList()));
            }
            return hashMap;
        }
        //当前数据不存在子表，则全是删除数据
        if(currentChildCollection ==  null || currentChildCollection.size() == 0){
            hashMap.put("delete", originChildCollection.stream().collect(Collectors.toList()));
            return hashMap;
        }

        //提取新增数据
        List<IEntityData> addDatas = currentChildCollection.stream().filter(item -> !originChildCollection.contains(item.getID())).collect(Collectors.toList());
        hashMap.put("insert", addDatas);
        //提取修改数据
        List<IEntityData> modifyDatas = currentChildCollection.stream().filter(item -> originChildCollection.contains(item.getID())).collect(Collectors.toList());
        hashMap.put("modify", modifyDatas);
        //提取删除数据,在当前集合中不存在
        List<IEntityData> deleteDatas = originChildCollection.stream().filter(item -> !currentChildCollection.contains(item.getID())).collect(Collectors.toList());
        hashMap.put("delete", deleteDatas);
        return hashMap;
    }
//
//        public override void initParams(IDictionary<string, object> pars)
//        {
//            base.initParams(pars);
//            foreach(var childDac in getChildDacList())
//            {
//                childDac.initParams(pars);
//            }
//        }
//

    public final String getTableNameByColumns(HashMap<String, String> columns, String keyColumnName, RefObject<String> keyDbColumnName, ArrayList<String> tableAlias) {
        IRepositoryAdaptor adaptor = getAdaptor();
        return adaptor.getTableNameByColumns(columns, keyColumnName, keyDbColumnName, tableAlias);
    }

    public final String getTableNameByRefColumns(HashMap<String, RefColumnInfo> columns, String keyColumnName, RefObject<String> keyDbColumnName, ArrayList<String> tableAlias) {
        IRepositoryAdaptor adaptor = getAdaptor();
        return adaptor.getTableNameByRefColumns(columns, keyColumnName, keyDbColumnName, tableAlias);
    }

    public final String getTableNameByRefColumns(TableNameRefContext tableNameRefContext) {
        IRepositoryAdaptor adaptor = getAdaptor();
        return adaptor.getTableNameByRefColumns(tableNameRefContext);
    }

    public final boolean isDatasEffective(ArrayList<String> dataIds, RefObject<ArrayList<String>> missingDataIds) {
        return isDatasEffectiveWithoutCache(dataIds, missingDataIds);
    }

    public final boolean isDatasEffective(ArrayList<String> dataIds, RefObject<ArrayList<String>> missingDataIds, String propName) {
        if (getUseDataCache()) {
            return isDatasEffectiveByCache(dataIds, missingDataIds);
        }
        return isDatasEffectiveWithoutCache(dataIds, missingDataIds, propName);
    }

    @Deprecated
    public final boolean isRef(String dataId, String propertyName) {
        return getEntityAdaptor().isRef(dataId, propertyName);
    }

    public final boolean isRef(String[] dataIds, String propertyName) {
        return getEntityAdaptor().isRef(dataIds, propertyName);
    }

    public boolean isDatasEffectiveByCache(ArrayList<String> dataIds, RefObject<ArrayList<String>> missingDataIds) {
        return false;
//		EntityDataCacheService.getInstance().getDatas(getCacheConfigID(), dataIds, missingDataIds);
//		return (missingDataIds.argvalue == null || missingDataIds.argvalue.isEmpty());
    }

    public final boolean isDatasEffectiveWithoutCache(ArrayList<String> dataIds, RefObject<ArrayList<String>> missingDataIds) {
        return getEntityAdaptor().isDatasEffective(dataIds, missingDataIds);
    }

    public final boolean isDatasEffectiveWithoutCache(ArrayList<String> dataIds, RefObject<ArrayList<String>> missingDataIds, String propName) {
        return getEntityAdaptor().isDatasEffective(dataIds, missingDataIds, propName);
    }

    public GspDbType getGspDbtype() {
        return getDbType();
    }

    public List<String> getDistinctFJM(String fjnPropertyName, EntityFilter filter, ArrayList<AuthorityInfo> authorityInfos, Integer parentLayer) {
        return getEntityAdaptor().getDistinctFJM(fjnPropertyName, filter, authorityInfos, parentLayer);
    }
}
