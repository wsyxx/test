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

package com.inspur.edp.bef.core.action.retrieve;


import com.inspur.edp.bef.api.action.assembler.IMgrActionAssembler;
import com.inspur.edp.bef.api.be.IBEManagerContext;
import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.api.parameter.retrieve.RespectiveRetrieveResult;
import com.inspur.edp.bef.api.parameter.retrieve.RetrieveParam;
import com.inspur.edp.bef.core.action.AuthorityUtil;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import com.inspur.edp.bef.spi.action.AbstractManagerAction;
import com.inspur.edp.cef.api.action.EditResult;

public class EditManagerAction extends AbstractManagerAction<EditResult> {
    private String dataID;

    public EditManagerAction(IBEManagerContext managerContext, String id) {
        super(managerContext);
        ActionUtil.requireNonNull(id, "id");
        this.dataID = id;
    }

    @Override
    public final void execute() {
        getBEManagerContext().checkAuthority("Retrieve");
//		AuthorityUtil.checkAuthority("Retrieve");
//		FuncSessionManager.getCurrentSession().getBefContext().setCurrentOperationType("Retrieve");
        IBusinessEntity be = getBEManagerContext().getEntity(dataID);
        setResult(be.edit());
        //SetRetrieveResult(com.inspur.edp.bef.core.be);
    }
}
