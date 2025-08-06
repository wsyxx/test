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

import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.NodeSortInfo;
import com.inspur.edp.cef.entity.condition.RetrieveFilter;
import com.inspur.edp.cef.entity.condition.SortCondition;
import com.inspur.edp.cef.entity.entity.IChildEntityData;
import com.inspur.edp.cef.repository.adaptor.AdaptorRetrieveParam;
import com.inspur.edp.cef.repository.adaptor.EntityRelationalAdaptor;
import com.inspur.edp.cef.repository.dbcolumninfo.DbColumnInfo;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import lombok.extern.slf4j.Slf4j;

import java.sql.SQLException;
import java.util.*;

/**
 * 子节点（子实体）持久化
 */
@Slf4j
public abstract class ChildEntityDac extends EntityDac {
    private EntityDac privateParentDac;

    protected ChildEntityDac(EntityDac parentDac) {
        privateParentDac = parentDac;
    }

    @Override
    protected final String getCacheConfigID() {
        return "";
    }

    @Override
    protected final boolean getUseDataCache() {
        return false;
    }

    @Override
    public Map<String, Object> getPars() {
        if (pars == null) {
            return getParentDac().getPars();
        }
        return pars;
    }

    @Override
    public java.util.HashMap<String, String> getVars() {
        if (getParentDac() != null) {
            return getParentDac().getVars();
        }
        return getVars();
    }

    public final EntityDac getParentDac() {
        return privateParentDac;
    }

    /**
     * 检索从表或者从从表
     * @param tableAlias
     * @param dbPars
     * @param adaptorRetrieveParam
     * @return
     */
    public final Map<String, List<IChildEntityData>> getDataByParentsWithPara(List<String> dataIds
            , java.util.ArrayList<String> tableAlias, List<DbParameter> dbPars, AdaptorRetrieveParam adaptorRetrieveParam) {
        String parentAlias = getParentDac().getEntityAdaptor().getWrappedTableAlias();
        if (!tableAlias.contains(parentAlias)) {
            tableAlias.add(parentAlias);
        }

        java.util.List<IChildEntityData> currentDatas =
                getDataWithParentJoinIds(dataIds,
                        tableAlias, tryCopyPars(dbPars), adaptorRetrieveParam);
        if (currentDatas == null || currentDatas.isEmpty()) {
            return null;
        }
        RetrieveFilter retrieveFilter = adaptorRetrieveParam.getRetrieveFilter();
        List<ChildEntityDac> childDacList = getChildEntityDac();
        for (ChildEntityDac childDac : childDacList) {
            if (retrieveFilter != null && retrieveFilter.isOnlyRetrieveSomeChilds() && retrieveFilter.isCanExcludedChilds() && !retrieveFilter.getRetrieveChildNodeList().contains(childDac.getNodeCode())){
                log.info("检索参数指定不检索子表[{}]的数据", childDac.getNodeCode());
                continue;
            }
            //对于从从表及以下数据，会造成sql数量激增且没有需求，暂不支持分页
            EntityFilter childFilter = adaptorRetrieveParam.getRetrieveFilter().getNodeFilters().get(childDac.getNodeCode());
            if(childFilter != null){
                childFilter.setIsUsePagination(false);
            }
            Map<String, List<IChildEntityData>> childData =
                    childDac.getDataByParentsWithPara(dataIds,  tableAlias, tryCopyPars(dbPars), adaptorRetrieveParam);
            if (childData == null || childData.size() == 0) {
                continue;
            }
            super.mergeChildDatas(childDac.getNodeCode(), convertToEntityDataList(currentDatas), childData);

        }
        Map<String, List<IChildEntityData>> map = new HashMap<>();
        for (IChildEntityData data :
                currentDatas) {
            if (map.containsKey(data.getParentID())) {
                List<IChildEntityData> childList = map.get(data.getParentID());
                childList.add(data);

            } else {
                List<IChildEntityData> childList = new ArrayList<>();
                map.put(data.getParentID(), childList);
                childList.add(data);
            }
        }
        return map;
    }

    protected final List<DbParameter> tryCopyPars(List<DbParameter> dbPars) {
        if (dbPars == null || dbPars.size() == 0) {
            return dbPars;
        }
        List<DbParameter> rez = new ArrayList<DbParameter>();
        for (DbParameter param : dbPars) {
            rez.add(param.Clone());
        }
        return rez;
    }

    private java.util.List<IChildEntityData> getDataWithParentJoinIds(List<String> dataIds, java.util.ArrayList<String> tableAlias, List<DbParameter> dbPars, AdaptorRetrieveParam adaptorRetrieveParam) {
        EntityRelationalAdaptor adapter = getEntityAdaptor();
        adapter.initParams(getPars());
        adapter.initVars(getVars());
        ArrayList<SortCondition> orderByConditon = getNodeSortConditions(getNodeCode(), adaptorRetrieveParam.getRetrieveFilter());
        return adapter.getDataWithParentJoinIds(dataIds, orderByConditon, tableAlias,
                dbPars, adaptorRetrieveParam);
    }


    /**
     * 当前子表与上级的关联条件（也可能是从从表与从表的。）JOIN PerfTestTestChild TestChild ON testSunzi.ParentID = TestChild.ID
     * JOIN 主表 主 on 从表.ParentID = 主.ID
     *
     * @return
     */
    protected String getParentJoin() {
        //getParentJoin
        return getEntityAdaptor().getParentJoin().replace("@ParentTableName@", getParentDac().getEntityAdaptor().innerGetTableName())
                .replace("@ParentTableAlias@", getParentDac().getEntityAdaptor().getWrappedTableAlias())
                .replace("@PrimaryID@", getParentDac().getEntityAdaptor().getWrappedTableAlias() + "." + getParentDac().getEntityAdaptor().getPrimaryKey());
    }


    public void deleteByParent(List<String> dataIds) throws SQLException {
        deleteChildren(dataIds);
        getEntityAdaptor().deleteByParent(dataIds);
    }
    // endregion
}
