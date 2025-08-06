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

package com.inspur.edp.cef.spi.scope;


import com.inspur.edp.cef.api.scope.ICefScopeNodeParameter;

import java.util.List;

public abstract class AbstractCefScopeExtension {

    private List privateParameters;

    public abstract void onSetComplete();

    public List<ICefScopeNodeParameter> getParameters() {
        return privateParameters;
    }

    public void setParameters(java.util.List<ICefScopeNodeParameter> value) {
        privateParameters = value;
    }

    protected final <T> List<T> getParamsGeneric() {
        return (List<T>) getParameters();
    }
}
