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

package com.inspur.edp.udt.core.Validation.adaptors;

import com.inspur.edp.cef.core.action.CompReflector;
import com.inspur.edp.cef.core.validation.builtinimpls.valadaptors.BaseValAdaptor;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.udt.api.Determination.IDeterminationContext;
import com.inspur.edp.udt.api.Validation.IValidationContext;

public abstract class UdtBaseValAdaptor extends BaseValAdaptor {

    public UdtBaseValAdaptor(Class type) {
        super(type, new CompReflector(type, IValidationContext.class, IChangeDetail.class));
    }
}
