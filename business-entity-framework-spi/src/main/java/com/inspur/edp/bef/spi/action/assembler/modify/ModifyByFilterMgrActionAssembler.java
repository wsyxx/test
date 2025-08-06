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

package com.inspur.edp.bef.spi.action.assembler.modify;

import com.inspur.edp.bef.api.be.IBEManagerContext;
import com.inspur.edp.bef.spi.action.assembler.MgrActionAssembler;
import com.inspur.edp.cef.entity.changeset.ModifyChangeDetail;
import com.inspur.edp.cef.entity.condition.EntityFilter;

public class ModifyByFilterMgrActionAssembler extends MgrActionAssembler {
    private ModifyChangeDetail privateChangeDetail;
    private EntityFilter privateFilter;

    public ModifyByFilterMgrActionAssembler(
            IBEManagerContext managerContext, EntityFilter filter, ModifyChangeDetail changeDetail) {
        super(managerContext);
        privateChangeDetail = changeDetail;
        privateFilter = filter;
    }

    protected final ModifyChangeDetail getChangeDetail() {
        return privateChangeDetail;
    }

    protected final EntityFilter getFilter() {
        return privateFilter;
    }
}
