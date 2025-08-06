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

package com.inspur.edp.bef.core.session.distributed.dac;

import com.inspur.edp.bef.core.session.distributed.close.AbnormalClosingUtil;
import com.inspur.edp.bef.core.session.distributed.common.DistributedLockWrapper;
import com.inspur.edp.bef.core.session.distributed.common.NoLock;
import com.inspur.edp.bef.core.session.storage.FuncSessionStorageFactory;
import com.inspur.edp.cef.spi.jsonser.base.StringUtils;
import io.iec.edp.caf.boot.context.CAFContext;

import java.util.concurrent.locks.Lock;

public class FuncSessionDbDac implements FuncSessionDac {

    private static FuncSessionDbDac instance = new FuncSessionDbDac();

    private FuncSessionDbDac() {
    }

    public static FuncSessionDbDac getInstance() {
        return instance;
    }

    @Override
    public Lock getFuncInstanceLock(String funcInstId) {
        if (StringUtils.isEmpty(funcInstId)) {
            return NoLock.getInstance();
        }
        return new DistributedLockWrapper("bef-func-lock:".concat(funcInstId));
    }


    public String getSessionListByToken(String token) {
        return AbnormalClosingUtil.getInstance().getSessionId(token, CAFContext.current.getCurrentSU());
    }

    @Override
    public void addSessionWithToken(String userSessionId, String token, String sessionId) {
        AbnormalClosingUtil.getInstance().setSessionRelationCacheInBiz(token, sessionId,
                CAFContext.current.getCurrentSU());
    }

    @Override
    public void removeSessionWithToken(String userSessionId, String token, String sessionId) {
        AbnormalClosingUtil.getInstance().removeSessionRelationCacheInBiz(token, sessionId,
                CAFContext.current.getCurrentSU());
    }

    @Override
    public void removeSession(String sessionId){
        //从持久化层移除session
        FuncSessionStorageFactory.getStorage().remove(sessionId);
    }
}
