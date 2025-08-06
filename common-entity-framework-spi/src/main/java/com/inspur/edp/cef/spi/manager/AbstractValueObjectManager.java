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

package com.inspur.edp.cef.spi.manager;

import com.inspur.edp.cef.api.manager.valueObj.ICefValueObjManagerContext;

public abstract class AbstractValueObjectManager extends AbstractDataTypeManager {
    public ICefValueObjManagerContext getValueObjContext() {
        return (ICefValueObjManagerContext) super.getContext();
    }

    public void setValueObjContext(ICefValueObjManagerContext value) {
        super.setContext(value);
    }
}
