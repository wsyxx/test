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

package com.inspur.edp.bef.core.scope;


import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.cef.core.scope.CefScope;
import com.inspur.edp.cef.core.scope.CefScopeManager;

public class BefScope extends CefScope {

    private final FuncSession session;

    public BefScope(FuncSession session) {
        this.session = session;
    }

    @Override
    protected CefScopeManager createScopeManagerInstance() {
        return BefScopeManager.getNewInstance(session);
    }
}
