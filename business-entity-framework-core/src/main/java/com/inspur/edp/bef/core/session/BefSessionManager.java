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

package com.inspur.edp.bef.core.session;

import com.inspur.edp.bef.api.services.IBefSessionManager;
import com.inspur.edp.bef.core.DotNetToJavaStringHelper;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.api.session.ICefSession;
import com.inspur.edp.cef.api.session.ICefSessionManager;

import java.time.Duration;

public class BefSessionManager implements IBefSessionManager, ICefSessionManager {
    @Override
    @Deprecated
    public final String createSession() {
        return FuncSessionManager.getCurrent().initSession().getSessionId();
    }

    @Override
    public String createSession(Duration duration) {
        return FuncSessionManager.getCurrent().initSession(duration).getSessionId();
    }

    @Override
    public final void closeCurrentSession() {
        String currId = FuncSessionManager.getCurrentFuncSessionId();
        if (DotNetToJavaStringHelper.isNullOrEmpty(currId)) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5068);
        }
        FuncSessionManager.getCurrent().closeSession(currId);
    }

    @Override
    public final String getCurrentSessionId() {
        return FuncSessionManager.getCurrentFuncSessionId();
    }

    @Override
    public ICefSession getCurrentSession() {
        return FuncSessionManager.getCurrentSession();
    }
}
