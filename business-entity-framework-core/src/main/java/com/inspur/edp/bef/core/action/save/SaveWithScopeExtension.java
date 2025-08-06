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

package com.inspur.edp.bef.core.action.save;

import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.api.befruntimeconfig.RuntimeConService;
import com.inspur.edp.bef.api.exceptions.DataVersionMismatchException;
import com.inspur.edp.bef.core.DebugAdapter;
import com.inspur.edp.bef.core.be.BEManager;
import com.inspur.edp.bef.core.be.BENodeEntity;
import com.inspur.edp.bef.core.lock.LockAdapter;
import com.inspur.edp.bef.core.lock.LockUtils;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import com.inspur.edp.bef.entity.exception.BefRunTimeException;
import com.inspur.edp.bef.spi.entity.CodeRuleInfo;
import com.inspur.edp.cdp.coderule.api.CodeRuleBEAssignService;
import com.inspur.edp.cdp.common.utils.spring.SpringUtil;
import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.IRootRepository;
import com.inspur.edp.cef.entity.changeset.ChangeType;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.changeset.ModifyChangeDetail;
import com.inspur.edp.cef.entity.changeset.Tuple;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.entity.IEntityDataCollection;
import com.inspur.edp.cef.entity.repository.DataSaveParameter;
import com.inspur.edp.cef.entity.repository.DataSaveResult;
import com.inspur.edp.cef.spi.entity.IAuthFieldValue;
import com.inspur.edp.cef.spi.scope.AbstractCefScopeExtension;
import com.inspur.edp.udt.entity.ISimpleUdtData;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public class SaveWithScopeExtension extends AbstractCefScopeExtension {

    /**
     * 只有使用ignoreLock的时候，才会执行版本检查，其余场景：默认修改加锁，认为不会冲突，不需要检查版本
     *
     * @param manager
     * @param group
     */
    private static void checkVersion(BEManager manager,
                                     Entry<String, ArrayList<SaveScopeNodeParameter>> group) {
        RuntimeConService service = SpringUtil.getBean(RuntimeConService.class);
        //资金自定义动作中切换session同时使用lcp和实体动作修改一条数据的场景会导致报错, 暂时增加兼容, 版本检查也很重要考虑一段时间后去掉兼容
        if (!LockAdapter.getInstance().isMobileClient() && !service.isUseIgnoreLock()) {
            return;
        }
        IRootRepository repository = manager.getRepository();
        if (!StringUtils.isEmpty(
                group.getValue().get(0).getBEContext().getBizEntity().getVersionControlPropertyName())) {
            for (SaveScopeNodeParameter par : group.getValue()) {
                if (par.getBEContext().isNew() || par.getBEContext().getOriginalData() == null) {
                    continue;
                }
                Date currVer = (Date) par.getBEContext().getOriginalData().getValue(par.getBEContext().getBizEntity().getVersionControlPropertyName());
                Date repoVer = repository.getVersionControlValue(par.getBEContext().getID());
                if (repoVer != null && repoVer.compareTo(new Date(0)) != 0
                        && (currVer == null || repoVer.compareTo(currVer) != 0)) {
                    throw new DataVersionMismatchException(group.getKey(),
                            Arrays.asList(par.getBEContext().getID()));
                }
            }
        }
    }

    private static String lock4MobileClient(Entry<String, ArrayList<SaveScopeNodeParameter>> group) {
        List<String> ids = new ArrayList(group.getValue().size());
        for (SaveScopeNodeParameter par : group.getValue()) {
            if (par.getBEContext().isNew()) {
                continue;
            }
            ids.add(par.getBEContext().getID());
        }
        if (ids.isEmpty()) {
            return null;
        }
        RefObject<String> groupId = new RefObject<>(null);
        if (!LockAdapter.getInstance().addLock(group.getKey(), ids, groupId, new RefObject<>(null))) {
            LockUtils.throwLockFailed(ids, null);
        }
        return groupId.argvalue;
    }

    private final static void trace(String mark, Object info, Exception e) {
        DebugAdapter.trace("SaveExt", mark, e, info);
    }

    private final List<SaveScopeNodeParameter> getParams() {
        return super.getParamsGeneric();
    }

    /**
     * 保存完成
     */
    @Override
    public void onSetComplete() {
        FuncSession currentSession = FuncSessionManager.getCurrentSession();
        trace(DebugAdapter.Mark_Begin, currentSession.getSessionId(), null);
        HashMap<String, ArrayList<SaveScopeNodeParameter>> groups = new HashMap<>();

        //对于保存，前面会循环缓存中的所有数据构造SaveScopeNodeParameter，不管有没有产生变更，这个地方进行过滤，只处理有变更的数据，这个过滤可以提前到组织数据的地方
        for (SaveScopeNodeParameter par : getParams()) {
            if (par.getBEContext().getTransactionalChange() == null) {
                continue;
            }
            String type = par.getBEContext().getBizEntity().getBEType();
            ArrayList<SaveScopeNodeParameter> list = groups.computeIfAbsent(type, (k) -> new ArrayList());
            list.add(par);
        }

        //按照类型分组处理，Key为beType
        for (Map.Entry<String, ArrayList<SaveScopeNodeParameter>> group : groups.entrySet()) {
            BEManager manager = (BEManager) currentSession.getFuncSessionItem(group.getKey()).getBEManager();
            trace("funcRun_savingBE", group.getKey(), null);

            String mobileLockGroup = null;
            if (LockAdapter.getInstance().isMobileClient()) {
                mobileLockGroup = lock4MobileClient(group);
            }
            try {
                //只有使用ignoreLock忽略自身&移动端的时候，才会执行版本检查，其余场景：默认修改加锁，认为不会冲突，不需要检查版本
                checkVersion(manager, group);
                List<Tuple<IChangeDetail, DataSaveParameter>> chgs = new ArrayList<>(group.getValue().size());
                ArrayList<CodeRuleParam> release = new ArrayList<>();
                for (SaveScopeNodeParameter par : group.getValue()) {
                    IChangeDetail change = par.getBEContext().getTransactionalChange();
                    BENodeEntity bizEntity = (BENodeEntity) par.getBEContext().getBizEntity();
                    if (change.getChangeType() == ChangeType.Deleted) {
                        collectReleaseCode(bizEntity, release);
                    }
                    if (change.getChangeType() == ChangeType.Modify) {
                        collectChildrenReleaseCode(change, par, release, par.getBEContext().getOriginalData(), bizEntity);
                    }
                    chgs.add(new Tuple<>(change, manager.getDataSavePar(change.getDataID())));
                }
                if (!chgs.isEmpty()) {
                    IRootRepository repository = manager.getRepository();
                    List<DataSaveResult> saveResults;
                    try {
                        trace("funcRunning_persisting", chgs, null);
                        saveResults = repository.save(chgs);
                    } catch (Throwable throwable) {
                        throw new BefRunTimeException(throwable);
                    }
                    trace("funcRunning_afterSaveVal", null, null);

                    for (int i = 0; i < chgs.size(); i++) {
                        manager.onAfterSaveDeterminate(chgs.get(i).getItem1().getDataID());
                    }

                    for (int i = 0; i < chgs.size(); i++) {
                        manager.onAfterSaveValidate(chgs.get(i).getItem1().getDataID(), saveResults.get(i));
                    }
                    trace("funcRunning_afterSaveValSuccess", null, null);
                }
                releaseCode(manager.getBEInfo().getBEID(), release);
                trace("funcRun_savedBE", group.getKey(), null);
            } finally {
                if (mobileLockGroup != null)
                    LockAdapter.getInstance().releaseLock(mobileLockGroup);
            }
        }
        //TODO: 与张伟庆讨论, 释放编号规则不受外部事务回滚影响, 所以此处如果后续处理产生异常再次执行保存可能导致重复释放,
        // 编号规则应该支持相同编号支持重复释放, 目前据说重复释放会导致重复生成, 于21/04/16讨论后其正在安排计划修改
    }

    private void releaseCode(String beId, ArrayList<CodeRuleParam> list) {
        if (list.isEmpty()) {
            return;
        }
        CodeRuleBEAssignService service = SpringBeanUtils.getBean(CodeRuleBEAssignService.class);
        for (CodeRuleParam item : list) {
            Map<String, Object> dataMap = item.getObjectDataMap();
            service.release(beId, item.getNodeCode(), item.getLabelId(), dataMap, item.getRuleId(), item.getCode());
        }
    }

    private void collectChildrenReleaseCode(IChangeDetail change, SaveScopeNodeParameter par,
                                            ArrayList<CodeRuleParam> release, IEntityData originalData, BENodeEntity parentEntity) {
        ModifyChangeDetail modifyChangeDetail = (ModifyChangeDetail) change;
        if (modifyChangeDetail.getChildChanges() == null
                || modifyChangeDetail.getChildChanges().size() == 0) {
            return;
        }
        for (Map.Entry<String, Map<String, IChangeDetail>> childChanges : modifyChangeDetail
                .getChildChanges().entrySet()) {
            if (childChanges.getValue() == null || childChanges.getValue().size() == 0) {
                continue;
            }
            String nodeCode = childChanges.getKey();
            IEntityDataCollection childDatas = originalData.getChilds().get(nodeCode);
            for (Map.Entry<String, IChangeDetail> childChange : childChanges.getValue().entrySet()) {
                switch (childChange.getValue().getChangeType()) {
                    case Added:
                        continue;
                    case Modify: {
                        IEntityData data = childDatas.getItem(childChange.getKey());
                        BENodeEntity childEntity = (BENodeEntity) parentEntity
                                .getChildBEEntity(nodeCode, data.getID());
                        collectChildrenReleaseCode(childChange.getValue(), par, release, data, childEntity);
                        break;
                    }
                    case Deleted: {
                        IEntityData data = childDatas.getItem(childChange.getKey());
                        BENodeEntity childEntity = (BENodeEntity) parentEntity
                                .getChildBEEntity(nodeCode, data.getID());
                        HashMap<String, CodeRuleInfo> beforeSave = childEntity.getBeforeSaveCodeRule();
                        addCodeRuleParam(beforeSave, release, childEntity.getContext());
                        HashMap<String, CodeRuleInfo> afterCreate = childEntity.getAfterCreateCodeRule();
                        addCodeRuleParam(afterCreate, release, childEntity.getContext());
                        break;
                    }
                }
            }
        }
    }

    /**
     * 收集需要释放的编号，包括当前主表数据，以及所有子表数据
     *
     * @param entity  主表或子表数据
     * @param release 待释放编号
     */
    private void collectReleaseCode(BENodeEntity entity, ArrayList<CodeRuleParam> release) {
        IEntityData data = entity.getBEContext().getOriginalData();
        HashMap<String, CodeRuleInfo> beforeSave = entity.getBeforeSaveCodeRule();
        addCodeRuleParam(beforeSave, release, entity.getContext());

        HashMap<String, CodeRuleInfo> afterCreate = entity.getAfterCreateCodeRule();
        addCodeRuleParam(afterCreate, release, entity.getContext());

        HashMap<String, IEntityDataCollection> children = data.getChilds();
        if (children == null || children.isEmpty()) {
            //没有子表则直接返回
            return;
        }

        for (Entry<String, IEntityDataCollection> entry : children.entrySet()) {
            String objectCode = entry.getKey();
            IEntityDataCollection childDatas = children.get(objectCode);
            for (IEntityData childData : childDatas) {
                BENodeEntity childEntity = (BENodeEntity) entity.getChildBEEntity(objectCode, childData.getID());
                //递归收集子表待释放编号
                collectReleaseCode(childEntity, release);
            }
        }
    }

    /**
     * 添加待释放编号
     *
     * @param codeRules 字段和其绑定的编码规则
     * @param result    待释放编号列表
     * @param context   当前数据上下文
     */
    private void addCodeRuleParam(HashMap<String, CodeRuleInfo> codeRules, ArrayList<CodeRuleParam> result, IBENodeEntityContext context) {
        if (codeRules == null || codeRules.isEmpty()) {
            //如果该对象没有绑定编码规则，则直接返回
            return;
        }
        IEntityData data = context.getOriginalData();
        String nodeCode = context.getCode();
        for (String key : codeRules.keySet()) {
            String code = getCodeValue(data, key);
            if (StringUtils.isEmpty(code)) {
                continue;
            }

            CodeRuleParam param = new CodeRuleParam();
            param.setCode(code);
            param.setLabelId(key);
            param.setRuleId(codeRules.get(key).getCodeRuleId());
            param.setData(data);
            param.setNodeCode(nodeCode);

            Map<String, IEntityData> dataMap = new HashMap<>();
            getCodeRuleDataMap(context, dataMap);
            param.setDataMap(dataMap);

            result.add(param);
        }
    }

    /**
     * 递归组织编码规则数据，包含当前数据，以及当前数据的所有父级数据
     *
     * @param context 当前数据上下文
     * @param dataMap 待返回的数据Map
     */
    private void getCodeRuleDataMap(IBENodeEntityContext context, Map<String, IEntityData> dataMap) {
        IEntityData data = context.getOriginalData();
        String nodeCode = context.getCode();
        dataMap.put(nodeCode, data);
        if (context.getParentContext() != null) {
            getCodeRuleDataMap(context.getParentContext(), dataMap);
        }
    }

    private String getCodeValue(IEntityData data, String codePropertyName) {
        Object tempVar = data.getValue(codePropertyName);
        String result = "";
        IAuthFieldValue authFieldValue = (IAuthFieldValue) ((tempVar instanceof IAuthFieldValue)
                ? tempVar : null);
        if (tempVar != null && tempVar instanceof ISimpleUdtData) {
            ISimpleUdtData data1 = (ISimpleUdtData) tempVar;
            if (data1.getValue() != null && data1.getValue() instanceof IAuthFieldValue) {
                result = ((IAuthFieldValue) data1.getValue()).getValue();
            } else if (data1.getValue() == null) {
                result = null;
            } else {
                result = String.valueOf(data1.getValue());
            }
        } else if (authFieldValue == null) {
            result = String.valueOf(data.getValue(codePropertyName));
        } else {
            result = authFieldValue.getValue();
        }
        return result;
    }
}
