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

import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.bef.entity.exception.ExceptionLevel;
import com.inspur.edp.cef.api.scope.ICefScopeNodeParameter;
import com.inspur.edp.cef.core.scope.CefScopeNode;
import com.inspur.edp.cef.core.scope.CefScopeStack;

import java.util.Stack;

class BefScopeStack extends CefScopeStack {

    private final Stack<CefScopeNode> scopeNodeStack = new Stack<>();

    @Override
    public int getCount() {
        return scopeNodeStack.size();
    }

    /**
     * 读取栈顶
     */
    @Override
    public CefScopeNode getTopNode() {
        return scopeNodeStack.peek();
    }

    /**
     * 出栈
     */
    @Override
    public void pop() {
        scopeNodeStack.pop();
    }

    /**
     * 入栈
     */
    @Override
    public void push(CefScopeNode node) {
        scopeNodeStack.push(node);
    }

    public final void addScopeParameter(ICefScopeNodeParameter parameter) {
        CefScopeNode node = getTopNode();
        if (node == null) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5026, null, ExceptionLevel.Error);
        }
        node.setParameter(parameter);
    }
}
