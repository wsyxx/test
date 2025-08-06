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

package com.inspur.edp.commonmodel.core.variable;

import com.inspur.edp.cef.api.session.ICefSessionItem;
import com.inspur.edp.cef.entity.accessor.base.IAccessor;
import com.inspur.edp.cef.variable.api.data.IVariableData;
import com.inspur.edp.cef.variable.api.manager.IVariableManager;
import com.inspur.edp.cef.variable.core.data.BufferManager;

public class VarBufferManager extends BufferManager {

    private IVariableManager privateVarManager;
    //region

    public VarBufferManager(ICefSessionItem session, IVariableManager varMgr) {
        super(session, varMgr.getAccessorCreator());
        this.privateVarManager = varMgr;
    }

    public final void initBuffer() {
        initCurrent();
        initReadonlyCurrent();
        if (getVarManager() != null) {
            super.getSessionItem().getVarListener().registListener(getCurrentData());
        }
    }

    private IAccessor initCurrent() {
        if (getVarManager() == null) {
            return null;
        }
        return InitBuffer_ZeroLevel((IVariableData) getVarManager().createDataType(), false);
    }

    private IAccessor initReadonlyCurrent() {
        if (getVarManager() == null) {
            return null;
        }
        return InitNextBuffer(true);
    }

    public IVariableData getCurrentData() {
        if (getVarManager() == null) {
            return null;
        }
        return (IVariableData) GetDataByLevel(0);
    }

    public IVariableData getReadonlyCurrentData() {
        return (IVariableData) GetDataByLevel(1);
    }

    public final IVariableManager getVarManager() {
        return privateVarManager;
    }
    //endregion
}
