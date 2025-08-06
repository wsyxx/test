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

package com.inspur.edp.bef.core.action.clear;

import com.inspur.edp.bef.api.action.VoidActionResult;
import com.inspur.edp.bef.api.be.BufferClearingType;
import com.inspur.edp.bef.api.be.IBEManagerContext;
import com.inspur.edp.bef.core.be.BEManagerContext;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import com.inspur.edp.bef.spi.action.AbstractManagerAction;

public class AutoClearBufferMgrAction extends AbstractManagerAction<VoidActionResult> {
    private String dataId;

    public AutoClearBufferMgrAction(IBEManagerContext managerContext) {
        super(managerContext);
    }

    @Override
    public final void execute() {
        BEFuncSessionBase sessionItem = ((BEManagerContext) getBEManagerContext()).getSessionItem();
        if (sessionItem.getInnerBufferClearingType() == BufferClearingType.None) {
            return;
        }

        getBEManagerContext().getBEManager().clearBuffer();
        if (sessionItem.getInnerBufferClearingType() == BufferClearingType.NextSave) {
            sessionItem.setInnerBufferClearingType(BufferClearingType.None);
        }
    }
}
