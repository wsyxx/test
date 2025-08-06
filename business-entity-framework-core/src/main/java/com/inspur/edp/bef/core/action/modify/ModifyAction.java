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

package com.inspur.edp.bef.core.action.modify;

import com.inspur.edp.bef.api.action.VoidActionResult;
import com.inspur.edp.bef.api.action.assembler.IBEActionAssembler;
import com.inspur.edp.bef.api.be.IBEContext;
import com.inspur.edp.bef.api.be.IBENodeEntity;
import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.api.befruntimeconfig.RuntimeConService;
import com.inspur.edp.bef.api.exceptions.BefEngineException;
import com.inspur.edp.bef.api.exceptions.ErrorCodes;
import com.inspur.edp.bef.core.action.AuthorityUtil;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.bef.core.be.CoreBEContext;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.lock.LockUtils;
import com.inspur.edp.bef.entity.befruntimeconfig.GspBefRuntimeConfig;
import com.inspur.edp.bef.entity.exception.BefExceptionBase;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.bef.entity.exception.ExceptionLevel;
import com.inspur.edp.bef.spi.action.AbstractAction;
import com.inspur.edp.cef.entity.accessor.base.IAccessor;
import com.inspur.edp.cef.entity.changeset.*;
import com.inspur.edp.cef.entity.entity.IMultiLanguageData;
import com.inspur.edp.cef.entity.entity.IValueObjData;
import com.inspur.edp.cef.entity.i18n.MultiLanguageInfo;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.commons.utils.StringUtils;

import java.util.Date;
import java.util.Map;

public class ModifyAction extends AbstractAction<VoidActionResult> {
    private static final String ENABLE_VERSION_CHECK = "enable-version-check";
    private static Boolean enableVersionCheck = null;
    private IChangeDetail changeDetail;

    public ModifyAction(IBEContext beContext, IChangeDetail changeDetail) {
        super(beContext);
        this.changeDetail = changeDetail;
    }

    /**
     * 设置变更集中的udt数据
     * @param change
     * @param context
     */
    public static void setNestedValue(IChangeDetail change, IBENodeEntityContext context) {
        if (!(change instanceof ModifyChangeDetail)) {
            return;
        }
        ModifyChangeDetail modifyChange = (ModifyChangeDetail) change;
        //针对UDT变更集进行赋值
        if (modifyChange.getPropertyChanges() != null) {
            for (Map.Entry<String, Object> pair : modifyChange.getPropertyChanges().entrySet()) {
                if (pair.getValue() instanceof ValueObjModifyChangeDetail) {
                    if (context.getCurrentData() == null) {
                        String[] tempVar = new String[]{context.getCode(), modifyChange.getDataID()};
                        throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5038, tempVar);
                    }
                    Object tempVar = context.getCurrentData().getValue(pair.getKey());
                    ((ValueObjModifyChangeDetail) pair.getValue()).setData((IValueObjData) ((tempVar instanceof IValueObjData) ? tempVar : null));
                }
            }
        }

        //目前看，VO设计器上不支持对UDT字段设置启用多语控件，前端无法传递udt字段的多语结构变更集，后端有可能直接构造
        if (modifyChange.getMultiLanguageInfos() != null) {
            for (Map.Entry<String, MultiLanguageInfo> pair : modifyChange.getMultiLanguageInfos().entrySet()) {
                String propName = pair.getKey().split(MultiLanguageInfo.MULTILANGUAGETOKEN)[0];

                for (Map.Entry<String, Object> item : pair.getValue().getPropValueMap().entrySet()) {
                    Object value = item.getValue();
                    if (!(value instanceof ValueObjModifyChangeDetail))
                        break;
                    ValueObjModifyChangeDetail multiChange = (ValueObjModifyChangeDetail) value;
                    IMultiLanguageData currentData = ((IMultiLanguageData) context.getCurrentData());
                    if (!currentData.getMultiLanguageInfos().containsKey(pair.getKey())) {
                        currentData.getMultiLanguageInfos().put(pair.getKey(), new MultiLanguageInfo());
                    }
                    MultiLanguageInfo currentDataMultiInfo = currentData.getMultiLanguageInfos().get(pair.getKey());
                    if (!currentDataMultiInfo.getPropValueMap().containsKey(item.getKey())) {
                        IValueObjData udtData = (IValueObjData) context.getCurrentData().getValue(propName);
                        if (udtData == null)
                            break;
                        IValueObjData copyData = (IValueObjData) udtData.copy();
                        currentDataMultiInfo.getPropValueMap().put(item.getKey(), copyData);
                    }

                    IValueObjData valueData = (IValueObjData) currentDataMultiInfo.getPropValueMap().get(item.getKey());
                    for (Map.Entry<String, Object> changeItem : multiChange.getPropertyChanges().entrySet()) {
                        valueData.setValue(changeItem.getKey(), changeItem.getValue());
                    }
                    multiChange.setData(valueData);
                }
            }
        }

        //处理子表变更集数据
        if (modifyChange.getChildChanges() != null) {
            for (Map.Entry<String, Map<String, IChangeDetail>> childChanges : modifyChange.getChildChanges().entrySet()) {
                for (Map.Entry<String, IChangeDetail> childChange : childChanges.getValue().entrySet()) {
                    if (!(childChange.getValue() instanceof ModifyChangeDetail)) {
                        continue;
                    }
                    IBENodeEntityContext childContext = (IBENodeEntityContext) ((IBENodeEntity) context.getDataType()).getChildBEEntity(childChanges.getKey(), childChange.getKey()).getContext();
                    setNestedValue(childChange.getValue(), childContext);
                }
            }
        }
    }

    /**
     * 设置反向变更集中udt变更集的data值
     * @param change
     * @param context
     */
    public static void setReverseNestedValue(IChangeDetail change, IBENodeEntityContext context){
        if (!(change instanceof ModifyChangeDetail)) {
            return;
        }
        ModifyChangeDetail modifyChange = (ModifyChangeDetail) change;
        //针对UDT变更集进行赋值
        if (modifyChange.getPropertyChanges() != null) {
            for (Map.Entry<String, Object> pair : modifyChange.getPropertyChanges().entrySet()) {
                if (pair.getValue() instanceof ValueObjModifyChangeDetail) {
                    if (context.getCurrentData() == null) {
                        String[] tempVar = new String[]{context.getCode(), modifyChange.getDataID()};
                        throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5038, tempVar);
                    }
                    Object tempVar = context.getCurrentData().getValue(pair.getKey());
                    //在这里进行udt值合并反向变更集！！！！
                    if(tempVar instanceof IAccessor){
                        IValueObjData valueObjData = (IValueObjData)tempVar;
                        ((IAccessor)valueObjData).acceptChange((IChangeDetail) pair.getValue());
                    }
                    ((ValueObjModifyChangeDetail) pair.getValue()).setData((IValueObjData) ((tempVar instanceof IValueObjData) ? tempVar : null));
                }
            }
        }

        //目前看，VO设计器上不支持对UDT字段设置启用多语控件，前端无法传递udt字段的多语结构变更集，后端有可能直接构造
        if (modifyChange.getMultiLanguageInfos() != null) {
            for (Map.Entry<String, MultiLanguageInfo> pair : modifyChange.getMultiLanguageInfos().entrySet()) {
                String propName = pair.getKey().split(MultiLanguageInfo.MULTILANGUAGETOKEN)[0];

                for (Map.Entry<String, Object> item : pair.getValue().getPropValueMap().entrySet()) {
                    Object value = item.getValue();
                    if (!(value instanceof ValueObjModifyChangeDetail))
                        break;
                    ValueObjModifyChangeDetail multiChange = (ValueObjModifyChangeDetail) value;
                    IMultiLanguageData currentData = ((IMultiLanguageData) context.getCurrentData());
                    if (!currentData.getMultiLanguageInfos().containsKey(pair.getKey())) {
                        currentData.getMultiLanguageInfos().put(pair.getKey(), new MultiLanguageInfo());
                    }
                    MultiLanguageInfo currentDataMultiInfo = currentData.getMultiLanguageInfos().get(pair.getKey());
                    if (!currentDataMultiInfo.getPropValueMap().containsKey(item.getKey())) {
                        IValueObjData udtData = (IValueObjData) context.getCurrentData().getValue(propName);
                        if (udtData == null)
                            break;
                        IValueObjData copyData = (IValueObjData) udtData.copy();
                        currentDataMultiInfo.getPropValueMap().put(item.getKey(), copyData);
                    }

                    IValueObjData valueData = (IValueObjData) currentDataMultiInfo.getPropValueMap().get(item.getKey());
                    for (Map.Entry<String, Object> changeItem : multiChange.getPropertyChanges().entrySet()) {
                        valueData.setValue(changeItem.getKey(), changeItem.getValue());
                    }
                    multiChange.setData(valueData);
                }
            }
        }

        //处理子表变更集数据
        if (modifyChange.getChildChanges() != null) {
            for (Map.Entry<String, Map<String, IChangeDetail>> childChanges : modifyChange.getChildChanges().entrySet()) {
                for (Map.Entry<String, IChangeDetail> childChange : childChanges.getValue().entrySet()) {
                    if (!(childChange.getValue() instanceof ModifyChangeDetail)) {
                        continue;
                    }
                    IBENodeEntityContext childContext = (IBENodeEntityContext) ((IBENodeEntity) context.getDataType()).getChildBEEntity(childChanges.getKey(), childChange.getKey()).getContext();
                    setReverseNestedValue(childChange.getValue(), childContext);
                }
            }
        }
    }

    @Override
    public final void execute() {
        //① CurrentData为空，这说明未获取成功，抛异常；
        if (!ActionUtil.getBEContext(this).hasData()) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5037, null, ExceptionLevel.Error, this.getBEContext().getID());
        }
        AuthorityUtil.checkDataAuthority(
                (IBEContext) this.getBEContext());
        LockUtils.checkLock((IBEContext) this.getBEContext());

        switch (changeDetail.getChangeType()) {
            case Added:
                throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5008, null, ExceptionLevel.Error, false);
                //case ChangeType.Deleted:
                //    DeleteAction.demandDeletePermission(Context);
                //    break;
            default:
                //DemandPermission(Context);
                break;
        }

        IChangeDetail currentChange = ActionUtil.getBEContext(this).getCurrentChange();
        if (currentChange != null) {
            switch (currentChange.getChangeType()) {
                //case ChangeType.Added://② 无Modify时新增场景，若传入变更集/当前变更集为新增，抛异常；
                //    throw new BefExceptionBase("Bdf", "Modify操作不支持新增。");
                case Deleted: //③ 若当前变更集为删，抛异常；
                    throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5009, null, ExceptionLevel.Error, true);
                default: //④ 若当前变更集为改，接收改/删，将变更赋值给BEContext.ChangeFromModify；
                    break;
            }

        }

        if(enableVersionCheck()) {
            //检查变更集数据版本
            checkDataVersion(ActionUtil.getBEContext(this), changeDetail);
        }
        //TODO:[cef]先支持一层udt
        setNestedValue(changeDetail, this.getBEContext());
        ActionUtil.getRootEntity(this).appendTempCurrentChange(changeDetail);
        //AcceptModifyChangeDetail(changeDetail, BEContext.ChangeFromModify);
    }

    @Override
    protected final IBEActionAssembler getAssembler() {
        return GetAssemblerFactory().getModifyActionAssembler((IBEContext) this.getBEContext(), changeDetail);
    }

    /**
     * 检查数据版本
     *
     * @param beContext
     */
    private void checkDataVersion(CoreBEContext beContext,IChangeDetail changeDetail) {
        //仅对于Modify类型的变更集，执行版本检查；非Modify类型的变更集，不执行版本检查；
        if(changeDetail==null || changeDetail.getChangeType()!= ChangeType.Modify)
            return;

        //如果当前BusinessEntity为null，则不检查；
        IBusinessEntity be = beContext.getBizEntity();
        if(be==null)
            return;

        //实体上无版本字段，则不检查
        String versionControlPropertyName = be.getVersionControlPropertyName();
        if(StringUtils.isEmpty(versionControlPropertyName))
            return;

        //如果变更集不是ModifyChangeDetail，则不检查；
        if(!(changeDetail instanceof AbstractModifyChangeDetail)){
            return;
        }
        AbstractModifyChangeDetail change = (AbstractModifyChangeDetail) changeDetail;
        //如果不存在版本，则返回
        if (change==null || change.getPropertyChanges() == null || change.getPropertyChanges().isEmpty() ||
                !change.getPropertyChanges().containsKey(versionControlPropertyName))
            return;
        //获取变更集对应的数据版本
        Object propValue = change.getItem(versionControlPropertyName);

        //如果当前版本为空，则不检查；
        if (propValue == null || !(propValue instanceof Date)){
            return;
        }
        Date changeDataVersion = (Date) propValue;

        //获取当前数据版本
        Date currentDataVersion = beContext.getBizEntity().getVersionControlPropValue();
        //如果当前版本与变更集的版本不一致，则抛出异常
        if (currentDataVersion != null && changeDataVersion.compareTo(currentDataVersion) != 0) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5096, null, ExceptionLevel.Error, true);
        }
    }

    private Boolean enableVersionCheck(){
        if(enableVersionCheck == null){
            synchronized (ModifyAction.class) {
                if(enableVersionCheck ==null) {
                    RuntimeConService runtimeConService = SpringBeanUtils.getBean(RuntimeConService.class);
                    GspBefRuntimeConfig runtimeConfig = runtimeConService.getRuntimeConfigById(ENABLE_VERSION_CHECK);
                    if(runtimeConfig!=null && "true".equals(runtimeConfig.getRuntimeConfig())){
                        enableVersionCheck = true;
                    }else{
                        enableVersionCheck = false;
                    }
                }
            }
        }
        return enableVersionCheck;
    }
}
