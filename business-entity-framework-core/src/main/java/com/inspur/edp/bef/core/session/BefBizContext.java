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

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.inspur.edp.bef.api.context.IBefBizContext;
import com.inspur.edp.bef.api.lcp.BefContext;
import com.inspur.edp.bef.api.repository.RepositoryConst;
import io.iec.edp.caf.core.context.BizContext;
import io.iec.edp.caf.core.context.BizContextExpirationPolicy;
import io.iec.edp.caf.core.session.Session;

import java.time.ZonedDateTime;

public class BefBizContext extends BizContext implements IBefBizContext {

    @JsonIgnore
    private BefContext befContext = null;

    public BefBizContext() {
    }

    public BefBizContext(String id, ZonedDateTime creationDate, Session parent, BizContextExpirationPolicy expirationPolicy) {
        super(id, creationDate, parent, expirationPolicy);
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setCreationDate(ZonedDateTime creationDate) {
        this.creationDate = creationDate;
    }

    /**
     * 获取BefContext上下文
     */
    @Override
    public BefContext getBefContext() {
        return this.befContext;
    }

    /**
     * 设置BefContext上下文
     *
     * @param context
     */
    @Override
    public void setBefContext(BefContext context) {
        this.befContext = context;
        String yearInfo = "2019";
        //String yearInfo = String.valueOf(CafContext.Current.Session.LoginTime.Year);
        this.befContext.getParams().put(RepositoryConst.Fiscal, yearInfo);
        this.befContext.setCurrentSessionId(this.getId());
    }

    /**
     * 是否包含指定key的变量
     *
     * @param key
     * @return
     */
    @Override
    public Boolean containsSessionItem(String key) {
        return this.getItems().containsKey(key);
    }

    /**
     * 返回跨请求的上下文变量
     *
     * @param key
     * @return
     */
    @Override
    public String getSessionItem(String key) {
        Object value = this.get(key);
        if (value != null && value instanceof String) {
            return (String) value;
        }
        return null;
    }

    /**
     * 设置跨请求的上下文变量
     *
     * @param key
     * @param value
     */
    @Override
    public void setSessionItem(String key, String value) {
        this.put(key, value);
    }
}
