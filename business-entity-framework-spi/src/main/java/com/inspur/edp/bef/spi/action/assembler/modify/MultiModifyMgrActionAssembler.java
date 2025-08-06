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
import com.inspur.edp.cef.entity.changeset.IChangeDetail;

public class MultiModifyMgrActionAssembler extends MgrActionAssembler {
    private java.util.ArrayList<IChangeDetail> privateChangeList;

    public MultiModifyMgrActionAssembler(
            IBEManagerContext managerContext, java.util.ArrayList<IChangeDetail> changeList) {
        super(managerContext);
        privateChangeList = changeList;
    }

    protected final java.util.ArrayList<IChangeDetail> getChangeList() {
        return privateChangeList;
    }
}
