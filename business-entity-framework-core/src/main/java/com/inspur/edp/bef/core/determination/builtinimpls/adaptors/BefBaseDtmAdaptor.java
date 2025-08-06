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

package com.inspur.edp.bef.core.determination.builtinimpls.adaptors;

import com.inspur.edp.bef.api.action.determination.IDeterminationContext;
import com.inspur.edp.bef.core.action.base.ActionUtil;
import com.inspur.edp.cef.api.determination.ICefDeterminationContext;
import com.inspur.edp.cef.core.action.CompReflector;
import com.inspur.edp.cef.core.determination.builtinimpls.dtmadaptors.BaseDtmAdaptor;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;

abstract class BefBaseDtmAdaptor extends BaseDtmAdaptor {

    //TODO:改改基类
    private final Class type;

    public BefBaseDtmAdaptor(String name, Class type) {
        super(name, type, new CompReflector(type, IDeterminationContext.class, IChangeDetail.class));
        this.type = type;
    }

    public BefBaseDtmAdaptor(String name, Class type, CompReflector reflector) {
        super(name, type, reflector);
        this.type = type;
    }

    @Override
    public void execute(ICefDeterminationContext ctx, IChangeDetail change) {
        String id = ActionUtil.getBizContextId();
        super.execute(ctx, change);
        ActionUtil.checkSessionChanged(id, null, ActionUtil.CATEGORY_DETERMINATION, type);
    }
}
