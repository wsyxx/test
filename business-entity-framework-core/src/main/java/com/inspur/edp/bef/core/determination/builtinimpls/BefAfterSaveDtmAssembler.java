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

package com.inspur.edp.bef.core.determination.builtinimpls;

import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.core.determination.DeterminationContext;
import com.inspur.edp.cef.api.dataType.base.ICefDataTypeContext;
import com.inspur.edp.cef.api.dataType.entity.ICefEntityContext;
import com.inspur.edp.cef.api.determination.ICefDeterminationContext;
import com.inspur.edp.cef.core.determination.builtinimpls.CefAfterSaveDtmAssembler;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;

/**
 * 保存后联动组装器
 */
public class BefAfterSaveDtmAssembler extends CefAfterSaveDtmAssembler {

    @Override
    public ICefDeterminationContext getDeterminationContext(ICefEntityContext iCefEntityContext) {
        return new DeterminationContext((IBENodeEntityContext) iCefEntityContext);
    }

    @Override
    public IChangeDetail getChangeset(ICefDataTypeContext iCefDataTypeContext) {
        return ((IBENodeEntityContext) iCefDataTypeContext).getTransactionalChange();
    }
}
