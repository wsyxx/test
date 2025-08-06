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

package com.inspur.edp.udt.spi.Determination;


import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.spi.determination.AbstractDeterminationAction;
import com.inspur.edp.udt.api.Determination.IDeterminationContext;

import javax.naming.Context;

public abstract class AbstractDetermination extends AbstractDeterminationAction {
    public AbstractDetermination(IDeterminationContext context, IChangeDetail change) {
        super(context, change);
    }

    public IDeterminationContext getUdtDtmContext() {
        return (IDeterminationContext) super.getContext();
    }
}
