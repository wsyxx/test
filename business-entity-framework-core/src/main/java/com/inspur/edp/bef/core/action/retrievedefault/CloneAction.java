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
import com.inspur.edp.bef.api.parameter.clone.CloneParameter;
import com.inspur.edp.bef.core.action.AuthorityUtil;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.bef.core.be.BusinessEntity;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import com.inspur.edp.bef.entity.exception.BefRunTimeException;
import com.inspur.edp.bef.spi.action.AbstractAction;

import java.lang.reflect.Method;

public class CloneAction extends AbstractAction<VoidActionResult> {
    private final String cloneDataID;
    private final String dataId;
    private final CloneParameter cloneParameter;

    public CloneAction(String cloneDataID, String dataId, CloneParameter cloneParameter) {
        this.cloneDataID = cloneDataID;
        this.dataId = dataId;
        this.cloneParameter = cloneParameter;
    }

    @Override
    public void execute() {
        AuthorityUtil.checkDataAuthority(FuncSessionManager.getCurrentSession().getBefContext().getCurrentOperationType(), ActionUtil.getBEContext(this));

        BusinessEntity be = ActionUtil.getRootEntity(this);

        setCloneValue(be);
    }

    //复制主表数据
    //id和编号不能复制
    private void setCloneValue(BusinessEntity businessEntity) {
        try {
            Class<?> c = Class.forName("com.inspur.edp.common.component.copydata.CloneUtil");
            for (Method method : c.getDeclaredMethods()) {
                if (method.getName().equals("execute")) {
                    method.invoke(c.newInstance(), cloneDataID, dataId, this.cloneParameter,
                            getBEContext().getModelResInfo().getCustomResource(getBEContext().getModelResInfo().getRootNodeCode()), businessEntity);
                    break;
                }
            }
        } catch (Exception e) {
            throw new BefRunTimeException(e);
        }
    }

    @Override
    protected IBEActionAssembler getAssembler() {
        return GetAssemblerFactory().getRetrieveDefaultActionAssembler((IBEContext) this.getBEContext());
    }
}
