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

package com.inspur.edp.bef.core.action.base;

import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.core.be.BEContext;
import com.inspur.edp.bef.core.be.BENodeEntityContext;
import com.inspur.edp.bef.core.be.CoreBEContext;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.spi.action.AbstractAction;
import com.inspur.edp.cef.core.entityaction.EntityActionExecutor;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BEEntityActionExecutor<T> extends EntityActionExecutor<T> {

    private BEFuncSessionBase sessionItem;
    private String beType;
    private String sessionId;

    public BEEntityActionExecutor(IBENodeEntityContext beCtx) {
        super.setContext(beCtx);
        beType = ActionUtil.getRootBEContext(beCtx).getBizEntity().getBEType();
        sessionItem = beCtx instanceof BENodeEntityContext ? ((BENodeEntityContext) beCtx).getSessionItem() : ((BEContext) beCtx).getSessionItem(); // currentSession.getFuncSessionItem(beType);
    }

    public IBENodeEntityContext getBEContext() {
        return (IBENodeEntityContext) super.getContext();
    }
//
//  public void setContext(IBENodeEntityContext value) {
//    super.setContext(value);
//  }

    public AbstractAction<T> getBEAction() {
        return (AbstractAction<T>) super.getAction();
    }

    public void setAction(AbstractAction<T> value) {
        super.setAction(value);
    }

    @Override
    protected void onBeforeExecute() {
        if (sessionItem.getActionMark() == null) {
            sessionItem.setActionMark(this);
        }
        super.onBeforeExecute();
    }

    @Override
    protected void onAfterExecute() {
        super.onAfterExecute();
        CoreBEContext rootBEContext = ActionUtil.getRootBEContext(getBEContext());
        rootBEContext.mergeIntoInnerChange();
        rootBEContext.acceptListenerChange();
        if (rootBEContext == getBEContext()) {
            IChangeDetail change = rootBEContext.getCurrentChange();
            if (change != null) {
                com.inspur.edp.bef.core.lock.LockUtils.checkLock(rootBEContext);
            }
        }
    }

    @Override
    protected void determinateAndValidate() {
        CoreBEContext rootBEContext = ActionUtil.getRootBEContext(getBEContext());
        if (!isOutmost()) {
            //解决场景：取消联动中执行新增数据：因为新增是内层的动作，无法记录修改的实体，导致在mgr的after方法中无法merge变更
            //todo 待验证，在联动中执行的动作，不会触发联动计算了？
            if(rootBEContext.getCurrentChange() != null){
                rootBEContext.getBEManagerContext().addModifiedEntity(rootBEContext.getBizEntity());
            }
            return;
        }
        super.determinateAndValidate();

        rootBEContext.mergeIntoInnerChange();
        rootBEContext.acceptListenerChange();
        rootBEContext.acceptTempChange();

        if(rootBEContext.getCurrentChange() != null){
            rootBEContext.getBEManagerContext().addModifiedEntity(rootBEContext.getBizEntity());
        }
    }

    @Override
    protected void onFinally() {
//    ActionUtil.checkSessionChanged(sessionId,beType,ActionUtil.CATEGORY_ENTITY_ACTION, getBEAction());
        if (isOutmost()) {
            sessionItem.setActionMark(null);
        }
    }

    private boolean isOutmost() {
        return this.equals(sessionItem.getActionMark());
    }

    @Override
    protected boolean handleException(RuntimeException e) {
        if (isOutmost()) {
            CoreBEContext rootBEContext = ActionUtil.getRootBEContext(getBEContext());
            rootBEContext.rejectChanges();
            rootBEContext.getBEManagerContext().removeModifiedEntity(rootBEContext.getID());
        }
        return super.handleException(e);
    }
}
