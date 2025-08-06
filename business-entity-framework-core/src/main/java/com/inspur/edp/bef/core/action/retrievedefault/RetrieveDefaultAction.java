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

package com.inspur.edp.bef.core.action.retrievedefault;

import com.inspur.edp.bef.api.action.VoidActionResult;
import com.inspur.edp.bef.api.action.assembler.IBEActionAssembler;
import com.inspur.edp.bef.api.be.IBEContext;
import com.inspur.edp.bef.core.action.AuthorityUtil;
import com.inspur.edp.bef.core.action.PrimaryKeyParser;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.bef.core.be.BusinessEntity;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.bef.entity.exception.BefRunTimeException;
import com.inspur.edp.bef.spi.action.AbstractAction;
import com.inspur.edp.bef.spi.entity.CodeRuleInfo;
import com.inspur.edp.bef.spi.event.retrievedefault.BefRetrieveDefaultBroker;
import com.inspur.edp.cdp.coderule.api.CodeRuleBEAssignService;
import com.inspur.edp.cef.entity.accessor.entity.IEntityAccessor;
import com.inspur.edp.cef.entity.changeset.AddChangeDetail;
import com.inspur.edp.cef.entity.entity.IEntityData;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.commons.utils.StringUtils;
import lombok.var;

import java.util.HashMap;
import java.util.Map;

public class RetrieveDefaultAction extends AbstractAction<VoidActionResult> {
    private final java.util.Map<String, Object> defaultValues;

    public RetrieveDefaultAction(java.util.Map<String, Object> defaultValues) {
        this.defaultValues = defaultValues;
    }

    @Override
    public void execute() {
        AuthorityUtil.checkDataAuthority(ActionUtil.getBEContext(this));

        BusinessEntity be = ActionUtil.getRootEntity(this);
        if (be.getBEContext().hasData()) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5051);
        }

        IEntityData ed = be.createEntityData(be.getID());

        IEntityData currData = (IEntityData) be.getBEContext().getBufferChangeManager().createCurrentBuffer(ed);
        be.getBEContext().setCurrentData(currData);
        dealDefaultValueAndCodeRule(be);
        be.getBEContext().startChangeListener();
        be.getBEContext().appendTempCurrentChange(new AddChangeDetail(currData));
        executeDetermination();
        be.getBEContext().acceptListenerChange();
    }

    private void dealDefaultValueAndCodeRule(BusinessEntity be) {
        try {
            BefRetrieveDefaultBroker.fireBeforeDealDefaultValue(be, defaultValues, ActionUtil.getBEContext(this).getCurrentData());
            assignDefaultValue(be);
            assignIntroducedValue(be);
            assignCode(be);
            BefRetrieveDefaultBroker.fireAfterDealDefaultValue(be, defaultValues, ActionUtil.getBEContext(this).getCurrentData());
        } catch (Exception e) {
            BefRetrieveDefaultBroker.fireExceptionStop(e);
            throw new BefRunTimeException(e);
        }
    }

    private void assignIntroducedValue(BusinessEntity be) {
        if (defaultValues == null || defaultValues.isEmpty()) {
            return;
        }

        IEntityAccessor entityAccessor = (IEntityAccessor) ActionUtil.getBEContext(this)
                .getCurrentData();
        IEntityData data = (IEntityData) entityAccessor.getInnerData();
        String primaryKey = PrimaryKeyParser.getPrimaryKey(be);
        for (Map.Entry<String, Object> pair : defaultValues.entrySet()) {
            //过滤掉主键值
            if(primaryKey.equalsIgnoreCase(pair.getKey())){
                continue;
            }
            data.setValue(pair.getKey(), pair.getValue());
        }
        if (!ActionUtil.getBEContext(this).getID().equals(data.getID())) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5052);
        }
        entityAccessor.setInnerData(data);
    }

    private void executeDetermination() {
        ActionUtil.getRootEntity(this).retrieveDefaultDeterminate();
    }

    @Override
    protected IBEActionAssembler getAssembler() {
        return GetAssemblerFactory().getRetrieveDefaultActionAssembler((IBEContext) this.getBEContext());
    }

    private void assignDefaultValue(BusinessEntity be) {
        be.assignDefaultValue(be.getBEContext().getCurrentData());
    }

    private void assignCode(BusinessEntity be) {
        IEntityData data = ActionUtil.getBEContext(this).getCurrentData();
        java.util.HashMap<String, CodeRuleInfo> codeInfo = be.getAfterCreateCodeRule();
        if (codeInfo == null || codeInfo.isEmpty()) {
            return;
        }
        HashMap<String, Object> map = new HashMap<>();
        map.put(be.getNodeCode(), data);
        CodeRuleBEAssignService service = SpringBeanUtils.getBean(CodeRuleBEAssignService.class);
        for (String key : codeInfo.keySet()) {
            var currentCodeValue = data.getValue(key);
            String stringValue = (currentCodeValue instanceof String) ? (String) currentCodeValue : null;
            if (!StringUtils.isEmpty(stringValue)) {
                continue;
            }
            String code = service.generate(
                    be.getBEContext().getBEManagerContext().getBEManager().getBEInfo().getBEID(),
                    be.getNodeCode(),
                    key,
                    map,
                    codeInfo.get(key).getCodeRuleId());
            data.setValue(key, code);
        }
    }
}
