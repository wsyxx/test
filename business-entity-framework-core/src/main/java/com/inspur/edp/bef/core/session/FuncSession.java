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

import com.inspur.edp.bef.api.be.IBEManager;
import com.inspur.edp.bef.api.lcp.BefContext;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.lock.LockService;
import com.inspur.edp.bef.core.scope.BefScopeManager;
import com.inspur.edp.bef.entity.exception.BefExceptionBase;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.api.session.ICefSession;
import com.inspur.edp.cef.api.session.ICefSessionItem;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.core.context.BizContextManager;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * 功能Session
 *
 * <p>一个功能session实例表示一次功能会话，它的生命周期从打开功能到关闭功能为止，期间访问的数据缓存以及相关状态和控制规则与其他功能完全隔离。
 * 一次会话的多次请求都能访问到之前处理过的数据。
 * <p>类中属性生命周期和FuncSession不一致，分为如下3种：
 * <p><i>1.请求级属性：使用transient标识，跨请求时该属性或状态不会被保留<i/>
 * <p><i>2.请求级属性，但不清理：使用transient标识，跨请求时该属性或状态不保证保留，属于历史原因，但BEF框架不得利用此特性<i/>
 * <p><i>3.Session级属性：生命周期同Session，多次请求能访问到之前处理过的数据</>
 */
public class FuncSession implements ICefSession {

    @Getter
    @Setter
    private boolean distributed;
    private final Duration persistenceDuration;
    public Stack<Map<String, ICefSessionItem>> sessionItemsStack = new Stack<>();

    // 请求级属性，但不能清理。因为单机部署或配置会话粘性时产品功能可能会在不同请求里访问该属性，应保证能访问到之前的值
    transient BefContext befContext;
    // 请求级属性，但对象不可变，无需在请求结束时清理
    private final transient LockService locker;

    /**
     * 功能SessionId
     *
     * <p>每一个功能Session实例在整个系统中都有一个独立的Id,与其他功能Session区分
     */
    private String privateSessionId;
    // 请求级属性
    //todo 请求结束时应清理，保证下次请求访问时的独立性
    private transient BefScopeManager privateScopeManager;

    // todo 当前fsmanager用此锁保证不会并发修改同一FuncSession，去粘性时更改此锁
    private final Lock sessionLock = new ReentrantLock();
    // 超时释放
    @Getter
    @Setter
    private LocalDateTime cafLastOn = LocalDateTime.now();//用于caf在redis中的超时控制, 临时增加解决zj不释放问题, 后期与caf解耦后就不需要了.
    @Getter
    private LocalDateTime lastOn;
    @Getter
    @Setter
    private boolean invalid = false;
    private Throwable ce;
    @Getter(onMethod_ = {@Override})
    @Setter
    private int version = 0;
    @Getter(onMethod_ = {@Override})
    @Setter
    private String userSessionId;

    public FuncSession(Duration persistenceDuration) {
        this(persistenceDuration, false);
    }

    public FuncSession(Duration persistenceDuration, boolean distributed) {
        this.persistenceDuration = persistenceDuration;
        lastOn = persistenceDuration != null ? LocalDateTime.now() : null;

        sessionItemsStack.push(new SessionItemMap());
        this.distributed = distributed;
        locker = new LockService(this);
        updateLast();
    }

    @Deprecated
    public FuncSession() {
        this(null);
    }

    public final String getSessionId() {
        return privateSessionId;
    }

    public final void setSessionId(String value) {
        privateSessionId = value;
    }

    public final LockService getLockService() {
        return locker;
    }

    public Lock getSessionLock() {
        return sessionLock;
    }

    public final BefScopeManager getScopeManager() {
        return privateScopeManager;
    }

    public final void setScopeManager(BefScopeManager value) {
        privateScopeManager = value;
    }

    public final BefContext getBefContext() {
        if (befContext == null) {
            //todo 前端传递的befsessionId不正确，fetch的时候会提示找不到业务上下文？若本id与当前业务上下文一致，则取当前
            if (this.getSessionId().equals(CAFContext.current.getContextId())) {
                befContext = BefContext.getCurrent();
            } else {
                //此funcSession非栈顶Session时，不能取当前
                BizContextManager bizContextManager = SpringBeanUtils.getBean(BizContextManager.class);
                BefBizContext bizContext = bizContextManager.fetch(BefBizContext.class, this.getSessionId());
                befContext = BefContext.getBefContext(bizContext);
            }
        }
        return befContext;
    }

    @Override
    public final Map<String, ICefSessionItem> getSessionItems() {
        return sessionItemsStack.peek();
    }

    public List<BEFuncSessionBase> getBESessionItems() {
        return getSessionItems().values().stream().filter(item -> (item instanceof BEFuncSessionBase))
                .map(item -> (BEFuncSessionBase) item).collect(Collectors.toList());
    }

    public final List<IBEManager> getAllBEManagers() {
        Collection<ICefSessionItem> beSessionItems = getSessionItems().values();
        ArrayList<IBEManager> rez =
                new ArrayList<IBEManager>(beSessionItems.size());
        for (ICefSessionItem beSession : beSessionItems) {
            if (!(beSession instanceof BEFuncSessionBase)) {
                continue;
            }
            if (((BEFuncSessionBase) beSession).getBEManager() == null) {
                continue;
            }
            rez.add(((BEFuncSessionBase) beSession).getBEManager());
        }
        return rez;
    }

    public final BEFuncSessionBase getFuncSessionItem(String beType) {
        ICefSessionItem rez = getSessionItems().get(beType);
        return (BEFuncSessionBase) rez;
    }

    public Stack<Map<String, ICefSessionItem>> getSessionItemsStack() {
        return sessionItemsStack;
    }

    void updateLast() {
        lastOn = LocalDateTime.now();
    }

    public Duration getPersistenceDuration() {
        return persistenceDuration;
    }

    public boolean isExpired() {
        if (persistenceDuration == null) {
            return false;
        }
        Duration dur = Duration.between(lastOn, LocalDateTime.now());
        return dur.compareTo(persistenceDuration) > 0;
    }

    public void invalid(Throwable ce) {
        invalid = true;
        this.ce = ce;
    }

    public void checkValid() {
        if (invalid) {
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5078, (Exception) ce);
        }
    }

    public Throwable getInvalidThrowable() {
        return ce;
    }

    public SessionItemMap newSessionItemMap() {
        return new SessionItemMap();
    }

    public class SessionItemMap implements Map<String, ICefSessionItem> {

        private final LinkedHashMap<String, ICefSessionItem> inner = new LinkedHashMap<>();

        public void innerPut(String key, ICefSessionItem value) {
            inner.put(key, value);
        }

        @Override
        public int size() {
            return inner.size();
        }

        @Override
        public boolean isEmpty() {
            return inner.isEmpty();
        }

        @Override
        public boolean containsKey(Object key) {
            return inner.containsKey(key);
        }

        @Override
        public boolean containsValue(Object value) {
            return inner.containsValue(value);
        }

        public <T extends ICefSessionItem> T itemAt(int index) {
            Iterator<ICefSessionItem> iterator = inner.values().iterator();
            for (int i = 0; i < index; ++i) {
                iterator.next();
            }
            return (T) iterator.next();
        }

        @Override
        public ICefSessionItem get(Object key) {
            return inner.get(key);
        }

        @Override
        public ICefSessionItem put(String key, ICefSessionItem value) {
            if (inner.putIfAbsent(key, value) != null) {
                throw new BefExceptionBase();
            }
            return null;
        }

        @Override
        public ICefSessionItem remove(Object key) {
            throw new BefExceptionBase();
        }

        @Override
        public void putAll(Map<? extends String, ? extends ICefSessionItem> m) {
            for (Entry<? extends String, ? extends ICefSessionItem> entry : m.entrySet()) {
                put(entry.getKey(), entry.getValue());
            }
        }

        @Override
        public void clear() {
            throw new BefExceptionBase();
        }

        @Override
        public Set<String> keySet() {
            return inner.keySet();
        }

        @Override
        public Collection<ICefSessionItem> values() {
            return inner.values();
        }

        @Override
        public Set<Entry<String, ICefSessionItem>> entrySet() {
            return Collections.unmodifiableSet(inner.entrySet());
        }
    }
}
