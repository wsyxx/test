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
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.NodeSortInfo;
import com.inspur.edp.cef.entity.condition.RetrieveFilter;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.cef.entity.entity.IChildEntityData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.repository.DataSaveParameter;
import com.inspur.edp.cef.repository.adaptor.AdaptorRetrieveParam;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.CefRunTimeException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import lombok.extern.slf4j.Slf4j;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public abstract class MainEntityDac extends EntityDac {


    /**
     * 批量检索数据
     * @param dataIds 要检索的数据ID集合
     * @return
     */
    public final java.util.List<IEntityData> retrieveByIds(java.util.List<String> dataIds) {
        return retrieveByIds(dataIds, null);
    }

    /**
     * 批量检索数据
     * @param dataIds 要检索的数据ID集合
     * @param retrieveFilter 检索参数
     * @return
     */
    public final java.util.List<IEntityData> retrieveByIds(java.util.List<String> dataIds, RetrieveFilter retrieveFilter) {
        if (dataIds == null || dataIds.size() < 1) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5059);
        }
        return retrieveByIdsFromAdapter(dataIds, retrieveFilter);
    }


    @Override
    public boolean isDatasEffectiveByCache(java.util.ArrayList<String> dataIds, RefObject<java.util.ArrayList<String>> missingDataIds) {
        java.util.List<IEntityData> datas = retrieveByIds(dataIds);
        missingDataIds.argvalue = new java.util.ArrayList<String>();
        java.util.ArrayList<String> tempDataIds = new java.util.ArrayList<String>();

        for (IEntityData item : datas) {
            if (item != null) {
                tempDataIds.add(item.getID());
            }
        }


        for (String item : dataIds) {
            if (tempDataIds.contains(item) == false) {
                missingDataIds.argvalue.add(item);
            }
        }
        return missingDataIds.argvalue.isEmpty();
    }

    /**
     * 从数据库批量检索数据
     * @param dataIds
     * @param retrieveFilter
     * @return
     */
    private java.util.List<IEntityData> retrieveByIdsFromAdapter(java.util.List<String> dataIds, RetrieveFilter retrieveFilter) {

        EntityFilter filter = null;
        if (retrieveFilter != null && retrieveFilter.getNodeFilters() != null) {
            if (this instanceof MainEntityDac && retrieveFilter.getNodeFilters().containsKey("RootNode"))
                filter = retrieveFilter.getNodeFilters().get("RootNode");
            else if (retrieveFilter.getNodeFilters().containsKey(this.getNodeCode()))
                filter = retrieveFilter.getNodeFilters().get(getNodeCode());
        }
        List<IEntityData> retrieveRezs = getEntityAdaptor().getDataByIds(dataIds, filter, retrieveFilter);
        if (retrieveRezs == null || retrieveRezs.size() < 1) {
            return null;
        }
        retrieveChildren(retrieveRezs, dataIds, new AdaptorRetrieveParam(getNodeCode(), retrieveFilter));

        return retrieveRezs;
    }

    public final IEntityData retrieveById(String dataId, java.util.ArrayList<NodeSortInfo> nodeSortConditions) throws SQLException {
        return retrieveById(dataId, nodeSortConditions, null);
    }

    public final IEntityData retrieveById(String dataId, ArrayList<NodeSortInfo> nodeSortInfos, RetrieveFilter retrieveFilter) {
        DataValidator.checkForEmptyString(dataId, "dataId");
        IEntityData data = retrieveByIdFromAdapter(dataId, nodeSortInfos, retrieveFilter);
        return data;
    }


    /**
     * 从数据库检索主表及其下级数据
     * @param dataId 主表数据Id
     * @param nodeSortConditions 来源于RetrieveParam中的NodeSortInfo设置，对于单条数据检索，以此属性为主,RetrieveFilter中设置的不生效
     * 为了兼容以前的代码：如果有属性传过来，覆盖RetrieveFilter中的属性
     * @param retrieveFilter
     * @return
     */
    private IEntityData retrieveByIdFromAdapter(String dataId, ArrayList<NodeSortInfo> nodeSortConditions, RetrieveFilter retrieveFilter) {
        AdaptorRetrieveParam param = new AdaptorRetrieveParam(getNodeCode(), retrieveFilter);
        IEntityData retrieveRez = getEntityAdaptor().getDataByIDWithPara(dataId, param);
        if (retrieveRez == null) {
            if(log.isInfoEnabled()){
                log.info("未检索到ID为[{}]的主表数据，对应实体编号:[{}]", dataId, getNodeCode());
            }
            return null;
        }
        compbineSortConditon(nodeSortConditions, retrieveFilter);
        retrieveChildren(Arrays.asList(retrieveRez), Arrays.asList(dataId), param);
        return retrieveRez;
    }

    /**
     * 整合排序条件, nodeSortConditions来源于RetrieveParam中的NodeSortInfo参数，对于单条数据检索，以此属性为主,RetrieveFilter中设置的不生效
     * 为了兼容以前的代码：如果有属性传过来，覆盖RetrieveFilter中的属性，如果没有传递RetrieveFilter中的也会生效
     * @param nodeSortConditions
     * @param retrieveFilter
     */
    private void compbineSortConditon(ArrayList<NodeSortInfo> nodeSortConditions, RetrieveFilter retrieveFilter){
        if(nodeSortConditions != null && nodeSortConditions.size() > 0){
            for(NodeSortInfo nodeSortInfo : nodeSortConditions){
                EntityFilter entityFilter = retrieveFilter.getNodeFilters().get(nodeSortInfo.getNodeCode());
                if(entityFilter == null){
                    entityFilter = new EntityFilter();
                    retrieveFilter.getNodeFilters().put(nodeSortInfo.getNodeCode(), entityFilter);
                }
                entityFilter.setSortConditions(nodeSortInfo.getSortConditions());
            }
        }
    }

    /**
     * 检索从表
     * @param retrieveResults 检索出的主表数据集合
     * @param dataIds 主表数据ID集合
     * @param adaptorRetrieveParam 检索参数
     */
    private void retrieveChildren(List<IEntityData> retrieveResults, List<String> dataIds, AdaptorRetrieveParam adaptorRetrieveParam) {
        List<ChildEntityDac> childDacList = getChildEntityDac();
        if (childDacList == null || childDacList.size() < 1) {
            return;
        }
        RetrieveFilter retrieveFilter = adaptorRetrieveParam.getRetrieveFilter();
        for (ChildEntityDac childDac : childDacList) {
            if (retrieveFilter != null && retrieveFilter.isOnlyRetrieveSomeChilds() && retrieveFilter.getRetrieveChildNodeList().contains(childDac.getNodeCode()) == false){
                log.info("检索参数指定不检索子表[{}]的数据", childDac.getNodeCode());
                continue;
            }
            java.util.Map<String, List<IChildEntityData>> childData = null;
            childData = childDac.getDataByParentsWithPara(dataIds, new java.util.ArrayList<String>(), null, adaptorRetrieveParam);
            if (childData == null || childData.isEmpty()) {
                continue;
            }
            if(dataIds != null && dataIds.size() == 1){
                //todo 解析的实现有问题，无法循环调用,后面处理一下批量检索的场景
                handleChildParentId(dataIds.get(0), childData);
            }
            //给子表赋值
            mergeChildDatas(childDac.getNodeCode(), retrieveResults, childData);
        }
    }

    /**
     * 针对IDP子表关联非主键字段，进行Map数据更改
     *
     * @param parentDataId
     * @param map
     */
    protected void handleChildParentId(String parentDataId, Map<String, List<IChildEntityData>> map) {

    }

    ///#endregion

    //region VersionControl
    public Date getVersionControlValue(String dataId) {
        DataValidator.checkForEmptyString(dataId, "dataId");
        return getEntityAdaptor().getVersionControlValue(dataId);
    }

    public HashMap<String, Date> getVersionControlValues(List<String> dataIds) {
        if (dataIds == null || dataIds.size() < 1) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5010);
        }
        return getEntityAdaptor().getVersionControlValues(dataIds);
    }

    /**
     * 批量保存数据
     * @param datas
     */
    public final void saveDatas(List<IEntityData> datas) {
        List<String> dataIds = datas.stream().map(IEntityData::getID).collect(Collectors.toList());
        List<IEntityData> originDatas = retrieveByIds(dataIds, null);
        try (DacSaveContext ctx = new DacSaveContext(getDbType(),true)) {
            for (IEntityData data : datas) {
                if(originDatas == null){
                    add(data);
                    continue;
                }
                IEntityData originData = originDatas.stream().filter(item -> item.getID().equals(data.getID())).findFirst().orElse(null);
                if(originData == null){
                    add(data);
                }
                else {
                    modify(data, originData, DataSaveParameter.Empty, ctx);
                }
            }
            ctx.getJDBCExecutor().flushBatch();
        } catch (Exception e) {
            throw new CefRunTimeException(e);
        }
    }
    //endregion
}
