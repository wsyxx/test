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

package com.inspur.edp.cef.core.scope;

import com.inspur.edp.cef.api.scope.ICefScopeNodeParameter;
import com.inspur.edp.cef.core.exception.ExceptionCode;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.cef.entity.exception.CefRuntimeBaseException;
import com.inspur.edp.cef.spi.scope.AbstractCefScopeExtension;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.BeansException;

public abstract class CefScopeManager {

    protected ScopeState scopeState;
    protected CefScopeManager() {
        this.scopeState = ScopeState.New;
    }

    //public static CefScopeManager Instance
    //{
    //    get
    //    {
    //        var rez = FuncSessionManager.CurrentSession.ScopeManager;
    //        if(rez == null)
    //        {
    //            FuncSessionManager.CurrentSession.ScopeManager =
    //                (rez = new CefScopeManager());
    //        }
    //        return rez;
    //    }
    //}

    /**
     * 启动Scope
     */
    public final void beginScope(String nodeId) {
        DataValidator.checkForEmptyString(nodeId, "nodeId");

        CefScopeNode scopeNode = new CefScopeNode();
        scopeNode.setID(nodeId);
        getScopeStack().push(scopeNode);
        this.scopeState = ScopeState.Ready;
    }

    /**
     * 回滚
     */
    public final void setAbort(String nodeId) {
        if(!(this.scopeState == ScopeState.Ready || this.scopeState == ScopeState.Running)){
            return;
        }
        DataValidator.checkForEmptyString(nodeId, "nodeId");

        CefScopeNode node = getScopeStack().getTopNode();
        checkNodeKey(nodeId, node.getID());
        getScopeStack().pop();
        this.scopeState = ScopeState.Aborted;
    }

    /**
     * 提交
     */
    public final void setComplete(String nodeId) {
        DataValidator.checkForEmptyString(nodeId, "nodeId");

        this.scopeState = ScopeState.Running;
        CefScopeNode node = getScopeStack().getTopNode();
        checkNodeKey(nodeId, node.getID());
        java.util.ArrayList<ICefScopeNodeParameter> listPara = node.getAllParameters();
        if (listPara != null && !listPara.isEmpty()) {
            ListIterator<ICefScopeNodeParameter> iterator = listPara.listIterator();
            //假设AB可以跨类型合并，C不可以 下面的组合AABBAACCAABB的处理逻辑：
            //1.循环分成三段:AABBAA、CC、AABB
            //2.第一段的AABBAA又会按类型分组:AAAA、BB分别执行；第二段：CC执行、第三段：分组AA、BB执行
            while (iterator.hasNext()) {
                ICefScopeNodeParameter currentPar = iterator.next();
                if (currentPar.isMergableCrossType()) {
                    iterateWithMergable(currentPar, iterator);
                } else {
                    iterateWithUnmergable(currentPar, iterator);
                }
            }
        }
        getScopeStack().pop();
        this.scopeState = ScopeState.Complete;
    }

    /**
     * 循环处理一批与指定参数类型一致的(类型为不可跨类型合并执行)参数集合，直到碰到参数类型不一致或者循环结束
     * @param currentPar 当前参数
     * @param iterator
     */
    private void iterateWithUnmergable(ICefScopeNodeParameter currentPar, ListIterator<ICefScopeNodeParameter> iterator) {
        ArrayList<ICefScopeNodeParameter> suitOfPara = new ArrayList<ICefScopeNodeParameter>();
        suitOfPara.add(currentPar);
        while (iterator.hasNext()) {
            ICefScopeNodeParameter par = iterator.next();
            if (currentPar.getParameterType().equals(par.getParameterType())) {
                suitOfPara.add(par);
            } else {
                iterator.previous();
                break;
            }
        }
        excuteSetComplete(currentPar.getParameterType(), suitOfPara);
    }


    /**
     * 循环处理一批类型为可跨类型合并执行参数集合，直到碰到不可跨类型合并的参数或者循环结束
     * @param currentPar
     * @param iterator
     */
    private void iterateWithMergable(ICefScopeNodeParameter currentPar, ListIterator<ICefScopeNodeParameter> iterator) {
        ArrayList<ICefScopeNodeParameter> suitOfPara = new ArrayList<ICefScopeNodeParameter>();
        suitOfPara.add(currentPar);
        while (iterator.hasNext()) {
            ICefScopeNodeParameter par = iterator.next();
            if (par.isMergableCrossType()) {
                suitOfPara.add(par);
            } else {
                iterator.previous();
                break;
            }
        }
        //按照类型重新分组、按类型分批执行
        Map<String, List<ICefScopeNodeParameter>> groups = suitOfPara.stream().collect(
                Collectors.groupingBy(item -> item.getParameterType()));
        for (Map.Entry<String, List<ICefScopeNodeParameter>> entry : groups.entrySet()) {
            excuteSetComplete(entry.getKey(), entry.getValue());
        }
    }

    /**
     * 校验nodeId是否一致
     */
    private void checkNodeKey(String nodeId, String stackNodeId) {
        if (!nodeId.equals(stackNodeId)) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_4034);
        }
    }

    public final void excuteSetComplete(String currentType, List<ICefScopeNodeParameter> suitOfPara)
            throws BeansException {
        //获取指定类型对应的扩展插件
        AbstractCefScopeExtension extension = CefScopeExtensionManager.getInstance()
                .getScopeExtension(currentType, suitOfPara);
        extension.onSetComplete();
    }

    protected abstract CefScopeStack getScopeStack();

    enum ScopeState{
        /**
         * 新建
         */
        New,
        Ready,
        Running,
        Complete,
        Aborted
    }
}
