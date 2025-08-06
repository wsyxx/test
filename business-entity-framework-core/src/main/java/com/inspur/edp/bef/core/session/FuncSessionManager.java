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
import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.core.DebugAdapter;
import com.inspur.edp.bef.core.action.base.ActionStack;
import com.inspur.edp.bef.core.action.modify.ModifyAction;
import com.inspur.edp.bef.core.be.BEManagerContext;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.lock.LockAdapter;
import com.inspur.edp.bef.core.lock.LockService;
import com.inspur.edp.bef.core.logger.BefSessionLoggerTrace;
import com.inspur.edp.bef.core.session.distributed.dac.FuncSessionDac;
import com.inspur.edp.bef.core.session.distributed.dac.FuncSessionDacFactory;
import com.inspur.edp.bef.core.session.filter.FuncSessionStateModeManager;
import com.inspur.edp.bef.core.session.storage.FuncSessionStorageFactory;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.bef.entity.exception.BefRunTimeException;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.commonmodel.core.session.SessionConfigService;
import com.inspur.edp.commonmodel.core.session.properties.BefSessionProperties;
import com.inspur.edp.commonmodel.core.session.properties.StateMode;
import com.inspur.edp.debugtool.api.Tracer;
import io.iec.edp.caf.boot.context.CAFBizContextHolder;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.core.context.BizContext;
import io.iec.edp.caf.core.context.BizContextBuilderNotFoundException;
import io.iec.edp.caf.core.context.BizContextManager;
import io.iec.edp.caf.core.context.BizContextNotFoundException;
import io.iec.edp.caf.core.context.FrameworkContext;
import io.iec.edp.caf.runtime.sessiongroup.api.manager.RuntimeCommonVariableService;
import io.iec.edp.caf.runtime.sessiongroup.api.manager.SessionItemMapService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;

@Slf4j
public class FuncSessionManager {

    //region editable
    private static final long SessionLockWait = 3600l;
    private static final Duration CAF_DURATION = Duration.ofMinutes(10);
    private static ConcurrentHashMap<String, List<String>> tokenBefBizContext;
    /**
     * 获取当前功能Session管理器
     */
    private static FuncSessionManager privateCurrent;

    // region Constructor
    static {
        privateCurrent = new FuncSessionManager();
    }

    private final RuntimeCommonVariableService tokenProvider;
    // endregion
    private BizContextManager bizContextManager;
    // region 属性字段
    private ConcurrentHashMap<String, ConcurrentHashMap<String, FuncSession>> buckets;

    private FuncSessionManager() {
        buckets = new ConcurrentHashMap<>();
        bizContextManager = SpringBeanUtils.getBean(BizContextManager.class);

        tokenProvider = SpringBeanUtils.getBean(RuntimeCommonVariableService.class);
        tokenBefBizContext = new ConcurrentHashMap<>();
//    dac = FuncSessionDacFactory.getDac();
        try {
            FuncSessionUtil.startScheduler(SessionValidityCheck.class, "SessionCheck", 10, 1);
        } catch (Throwable t) {
            log.error("SessionValidityCheck定时任务启动失败", t);
            throw t;
        }
    }

    /**
     * 当前功能id
     */
    public static String getCurrentFuncSessionId() {
        String bc = getCurrBizContextId();
        if (StringUtils.isEmpty(bc)) {
            return null;
        }
        if (getCurrent().getBucket(FuncSessionUtil.getTenantId()).get(bc) != null) {
            return bc;
        } else {
            return getCurrent().getSession(bc) != null ? bc : null;
        }
    }

    public static FuncSession getCurrentSession() {
        String bc = getCurrBizContextId();
        return bc == null ? null : getCurrent().getSession(bc);
    }

    public static FuncSessionManager getCurrent() {
        return privateCurrent;
    }
    // endregion

    public static ConcurrentHashMap<String, List<String>> getTokenBefBizContextId() {
        return tokenBefBizContext;
    }

    public static void removeBizContextId(String token) {
        tokenBefBizContext.remove(token);
    }

    //region util method
    private static final String getCurrBizContextId() {
        BizContext ctx = CAFContext.current.getBizContext();
        return ctx != null ? ctx.getId() : null;
    }

    private FuncSessionDac getDefaultDac() {
        return FuncSessionDacFactory.getDac();
    }

    public ConcurrentHashMap<String, ConcurrentHashMap<String, FuncSession>> getBuckets() {
        return buckets;
    }

    /**
     * 获取当前功能Session
     *
     * @param funcSessionId 功能SessionID
     * @return 如果传入的SessioinId对应的功能Session已经被释放，返回null
     * @throws NullPointerException 如果传入的funcSessionId为null或Empty,抛出此异常
     */
    public final FuncSession getSession(String funcSessionId) {
        Objects.requireNonNull(funcSessionId);
        FuncSession rez = getBucket(FuncSessionUtil.getTenantId()).get(funcSessionId);
        if (rez != null) {
            rez.updateLast();
            prolongBizContext(rez);
        }
        return rez;
    }

    //创建功能Session
    public final FuncSession initSession() {
        return this.initSession(null);
    }

    public final FuncSession initSession(Duration duration) {
        String curToken = getFrameworkToken();
        String preBefContext = getCurrentFuncSessionId();
        BefBizContext bizContext;
        try {
            bizContext = bizContextManager.createRootContext(BefBizContext.class, 2, TimeUnit.DAYS, BefBizContextSerializer.class.getTypeName());
        } catch (BizContextBuilderNotFoundException e) {
            throw new BefRunTimeException(e);
        }

        if (!StringUtils.isEmpty(curToken)) {
            Map<String, Object> siMap = SpringBeanUtils.getBean(SessionItemMapService.class)
                    .getSessionItemByToken(curToken);
            if (siMap != null)
                bizContext.put(siMap);
        }
        tranceSetSessionInfo(bizContext, !FuncSessionStateModeManager.getInstance().isInProc());
        CAFBizContextHolder.setCurrentContext(bizContext);
        FuncSession funcSession = new FuncSession(duration);
        funcSession.setSessionId(bizContext.getId());
        funcSession.setUserSessionId(getUserSessionId());
        funcSession.befContext = bizContext.getBefContext();
        getBucket(FuncSessionUtil.getTenantId()).put(funcSession.getSessionId(), funcSession);
        BefSessionLoggerTrace.setTraceInformation(bizContext, funcSession, tokenProvider.getCommonVariableContext());
        if (StringUtils.isNotEmpty(preBefContext) || ActionStack.isEmpty() == false) {
            ActionStack.createNewStackNode(funcSession.getSessionId());
        }
        return funcSession;
    }

    /**
     * 根据Bef业务上下文构建BefSession
     * @param bizContext
     * @return
     */
    private FuncSession initSessionWithBizContext(BefBizContext bizContext){
        CAFBizContextHolder.setCurrentContext(bizContext);
        FuncSession funcSession = new FuncSession(null);
        funcSession.setSessionId(bizContext.getId());
        funcSession.setUserSessionId(getUserSessionId());
        funcSession.befContext = bizContext.getBefContext();
        BefSessionLoggerTrace.setTraceInformation(bizContext, funcSession, tokenProvider.getCommonVariableContext());
        return funcSession;
    }
    //前端专用
    public String initSessionWithToken(String funcInstanceId) {
        FuncSessionDac dac = getDefaultDac();

        Lock funcLock = dac.getFuncInstanceLock(funcInstanceId);
        funcLock.lock();
        try {
            String token = getFrameworkToken();
            FuncSession session = initSession(null);
            if (!StringUtils.isEmpty(token)) {
                dac.addSessionWithToken(session.getUserSessionId(), token, session.getSessionId());
            }
            return session.getSessionId();
        } finally {
            funcLock.unlock();
        }
    }

    /**
     * 关闭Session、Token，BFF中会直接调用
     *
     * @param sessionId
     */
    public void closeSessionWithToken(String sessionId) {
        String token = getFrameworkToken();
        FuncSession session = getSession(sessionId);
        closeSession(sessionId);
        if (!StringUtils.isEmpty(token)) {
            getDefaultDac().removeSessionWithToken(session.getUserSessionId(), token, session.getSessionId());
        }
    }

    @Deprecated
    public String tryInitSessionWithToken() {
        return tryInitSessionWithToken(null, false);
    }

    /**
     * 尝试根据功能菜单信息还原BefSession，在VO层会直接调用
     *  1.启用会话复用时，不会触发createSession请求，需要借助FSManager的tryConnect方法创建
     *  2.表单初始化,如果有很多请求触发，前端表示不会同步等待触发，有可能后面的请求会早于createSession执行(这个地方有问题，createSession总是创建新会话，如果不是第一个执行会覆盖前面创建的)
     *  3.启用会话复用时，组合表单token、func-inst-id一致
     * @param funcInstanceId
     * @return
     */
    public String tryInitSessionWithToken(String funcInstanceId) {
        return tryInitSessionWithToken(funcInstanceId, true);
    }

    private String tryInitSessionWithToken(String funcInstanceId, boolean isNeedToken) {
        FuncSessionDac dac = getDefaultDac();
        Lock funcLock = dac.getFuncInstanceLock(funcInstanceId);
        funcLock.lock();
        try {
            //对于前端表单来说，token是必须要携带的
            String token = getFrameworkToken();
            if (StringUtils.isEmpty(token)) {
                if(isNeedToken && log.isInfoEnabled()){
                    log.info("未获取到Token信息,请确认请求头信息。对应funcInstanceId:{}", funcInstanceId);
                }
                return initSession(null).getSessionId();
            }
            String existing = dac.getSessionListByToken(token);
            if (!StringUtils.isEmpty(existing)) {
                try{
                    BefBizContext bizContext = bizContextManager.fetch(BefBizContext.class, existing);
                    CAFBizContextHolder.setCurrentContext(bizContext);
                    if(!FuncSessionStateModeManager.getInstance().isInProc()){
                        FuncSession existSession = FuncSessionManager.getCurrent().getFuncSession(bizContext.getId());
                        FuncSessionManager.getCurrent().restoreFuncSessionFromStore(bizContext.getId(), existSession, bizContext);
                    }
                    return bizContext.getId();
                }
                catch (Throwable throwable){
                    log.error("获取BefBizContext出错", throwable);
                }
            }
            FuncSession session = initSession(null);
            dac.addSessionWithToken(session.getUserSessionId(), token, session.getSessionId());
            return session.getSessionId();
        } finally {
            funcLock.unlock();
        }
    }

    /**
     * 正常关闭功能Session
     *
     * @param funcSessionId 功能SessionID
     */
    public final void closeSession(String funcSessionId) {
        Objects.requireNonNull(funcSessionId, "funcSessionId");
        DebugAdapter.trace("closeSession", DebugAdapter.Mark_Begin, null, funcSessionId);
        BizContext bizContext = CAFBizContextHolder.getCurrentContext().orElse(null);
        if (bizContext != null) {
            if (funcSessionId.equals(bizContext.getId())) {
                CAFBizContextHolder.releaseCurrentContext();
            }
            SpringBeanUtils.getBean(BizContextManager.class).destroy(funcSessionId);
        }
        FuncSession session = getSession(funcSessionId);
        ActionStack.popPreStackNode();
        if (session == null) {
            DebugAdapter.trace("closeSession", "[Error]funcEnd", null, "session不存在");
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5019, funcSessionId);
        }
        clearLock(funcSessionId);
        getDefaultDac().removeSession(funcSessionId);
        removeSessionBucket(funcSessionId);
        DebugAdapter.trace("closeSession", DebugAdapter.Mark_End, null, funcSessionId);
    }

    /**
     * 非正常关闭功能Session
     *
     * @param funcSessionId 功能SessionID
     */
    public final FuncSession closeSessionWithDestroy(String funcSessionId) {
        return closeSessionWithDestroy(funcSessionId, true);
    }

    public final FuncSession closeSessionWithDestroy(String funcSessionId, boolean removeDac) {
        DataValidator.checkForEmptyString(funcSessionId, "funcSessionID");
        FuncSession session = getBucket(FuncSessionUtil.getTenantId()).get(funcSessionId);
        if (session != null) {
            session.getLockService().releaseAllLocks();
        }
        try {
            SpringBeanUtils.getBean(BizContextManager.class).destroy(funcSessionId);
        } catch (BizContextNotFoundException e) {
            log.warn("销毁session:{}异常", funcSessionId, e);
        }
        LockAdapter.getInstance().removeBatchLockByContext(funcSessionId);
        if (removeDac) {
            getDefaultDac().removeSession(funcSessionId);
        }
        removeSessionBucket(funcSessionId);
        DebugAdapter.trace("closeSessionWithDestroy", DebugAdapter.Mark_End, null, funcSessionId);
        return session;
    }


    private ConcurrentHashMap<String, FuncSession> getBucket(String tenantId) {
        ConcurrentHashMap<String, FuncSession> rez = buckets.get(tenantId);
        if (rez == null) {
            rez = new ConcurrentHashMap<>(1024, 1024);
            ConcurrentHashMap<String, FuncSession> existing = buckets.putIfAbsent(tenantId, rez);
            if (existing != null) {
                rez = existing;
            }
        }
        return rez;
    }

    @Deprecated
    public final List<IBEManager> getAllBEManagers() {
        return getCurrentSession().getAllBEManagers();
    }

    public final void clearLock(String funcSessionId) {
        FuncSession session = getSession(funcSessionId);
        LockService service = session.getLockService();
        service.releaseAllLocks();
    }

    /**
     * 获取指定ID的FuncSession对象。如果找不到，则返回null。
     *
     * @throws IllegalArgumentException 当funcSessionId为空
     */
    @Nullable
    public final FuncSession getFuncSession(@Nonnull String funcSessionId) {
        if (StringUtils.isEmpty(funcSessionId)) {
            throw new IllegalArgumentException("funcSessionId is empty");
        }
        return getBucket(FuncSessionUtil.getTenantId()).get(funcSessionId);
    }

    /**
     * 设置或替换FuncSession。用途：去粘性时获取并设置FuncSession
     *
     * @throws IllegalArgumentException 当funcSession为null或sessionId为空
     */
    public final void setFuncSession(FuncSession funcSession) {
        if (funcSession == null) {
            throw new IllegalArgumentException("funcSession is null");
        }
        if (StringUtils.isEmpty(funcSession.getSessionId())) {
            throw new IllegalArgumentException("funcSession.sessionId is empty");
        }
        CAFBizContextHolder.setCurrentContext((BizContext) funcSession.getBefContext().getBefBizContext());
        this.getBucket(FuncSessionUtil.getTenantId()).put(funcSession.getSessionId(), funcSession);
    }

    /**
     * 移除指定id的Session
     *
     * @param funcSessionId sessionID
     * @return 被移除的Session
     */
    public void removeSessionBucket(String funcSessionId) {
        ////todo 待改回private
        getBucket(FuncSessionUtil.getTenantId()).remove(funcSessionId);
    }
    //endregion

    public void prolong(FuncSession session) {
        prolongBizContext(session);
    }

    private final String getFrameworkToken() {
        FrameworkContext frmContext;
        try {
            frmContext = tokenProvider.getCommonVariableContext();
        } catch (Throwable e) {
            frmContext = null;
            log.error("获取FrameworkContext出错", e);
        }
        return frmContext == null ? null : frmContext.getToken();
    }
    //endregion

    private final String getUserSessionId() {
        String currentSession = CAFContext.current.getSessionId();

        if (StringUtils.isEmpty(currentSession))
            throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5024);

        return currentSession;
    }

    /**
     * 跟踪Session创建信息
     *
     * @param bizContext    刚创建的BizContext
     * @param distributable 是否分布式
     */
    private void tranceSetSessionInfo(BefBizContext bizContext, boolean distributable) {
        if (Tracer.isEnabled()) {
            try {
                ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) RequestContextHolder
                        .getRequestAttributes();
                String requestHeaderSessionId = null;
                if (servletRequestAttributes != null && servletRequestAttributes.getRequest() != null) {
                    requestHeaderSessionId = servletRequestAttributes.getRequest().getHeader("x-caf-runtime-context");
                }
                if (requestHeaderSessionId != null) {
                    FuncSession existing = getBucket(FuncSessionUtil.getTenantId()).get(requestHeaderSessionId);
                    BefBizContext existingContext = null;
                    try {
                        existingContext = bizContextManager.fetch(BefBizContext.class, requestHeaderSessionId);
                    } catch (Throwable throwable) {
                        log.error("获取BizContext出错", throwable);
                    }
                    String userName = "未获取到用户名";
                    if (CAFContext.current != null && CAFContext.current.getCurrentSession() != null) {
                        userName = CAFContext.current.getCurrentSession().getUserName();
                    }
                    String log = "用户名：" + userName + "，请求中的sessionId:" + requestHeaderSessionId +
                            "，内存中是否有当前session：" + (existing != null) + "，redis中是否有当前session：" + (existingContext != null);
                    DebugAdapter.trace("initSessionHasSessionId", DebugAdapter.Mark_Begin, null, requestHeaderSessionId, log);
                    DebugAdapter.trace("bucket&redis", DebugAdapter.Mark_Begin, null, existing != null, existingContext != null);
                } else {
                    DebugAdapter.trace("initSession", DebugAdapter.Mark_Begin, null, bizContext.getId(), distributable);
                }
            } catch (Throwable throwable) {
                log.error("跟踪Session信息出错", throwable);
            }
        }
    }

    /**
     * 更新最后访问时间，为BizContext续期
     *
     * @param session
     */
    private void prolongBizContext(FuncSession session) {
        LocalDateTime now = LocalDateTime.now();
        Duration dur = Duration.between(session.getCafLastOn(), now);
        if (dur.compareTo(CAF_DURATION) > 0) {
            bizContextManager.prolong(session.getSessionId());
            session.setCafLastOn(now);
        }
    }

    /**
     * 还原BefSession，过滤器还原会话调用
     * @param funcSessionId 要还原的功能会话ID
     * @param existFuncSession 当前内存中的会话
     */
    public void restoreFuncSessionFromStore(String funcSessionId, FuncSession existFuncSession) {
        restoreFuncSessionFromStore(funcSessionId, existFuncSession, null);
    }

    /**
     * 还原BefSession
     * @param funcSessionId
     * @param befBizContext 如果bef业务上下文不为空，但是未获取到BefSession的话，可以重新创建一个,不抛出异常(tryInitSessionWithToken)
     */
    public void restoreFuncSessionFromStore(String funcSessionId, FuncSession existFuncSession, BefBizContext befBizContext) {
        FuncSession funcSession = null;
        try{
            funcSession = FuncSessionStorageFactory.getStorage().getAndMarkUsing(funcSessionId, existFuncSession);
        }
        catch (Throwable throwable){
            //针对页面加载时，多个请求并发访问，前一个请求创建的BefSession还没有序列化到redis时，后一个请求从redis获取这种场景不报错。
            if(befBizContext == null){
                throw throwable;
            }
        }

        if (funcSession == null) {
            if(befBizContext != null){
                funcSession = initSessionWithBizContext(befBizContext);
            }
        }
        if(funcSession != null){
            FuncSessionManager.getCurrent().setFuncSession(funcSession);
            if (funcSession == existFuncSession) {
                return;
            }

            //处理还原的变更集，给udt变更集的data赋值。
            handelNestedChange(funcSession);
        }
    }

    /**
     * //处理还原的变更集，给udt变更集的data赋值。
     * @param funcSession
     */
    private void handelNestedChange(FuncSession funcSession){
        if(funcSession.getSessionItems() != null && funcSession.getSessionItems().size() > 0){
            for(BEFuncSessionBase funcSessionBase : funcSession.getBESessionItems()){
                //为了处理udt变更集中的data
                for(Map.Entry<String, Map<Integer, IChangeDetail>> entry: funcSessionBase.getChanges().entrySet()){
                    String dataId = entry.getKey();
                    Map<Integer, IChangeDetail> value = entry.getValue();
                    if(value != null){
                        IBusinessEntity be = ((BEManagerContext) funcSessionBase.getBEManager().getContext()).getEntity(dataId);
                        synchronized (value){
                            for(Map.Entry<Integer, IChangeDetail> item: value.entrySet()){
                                if(item.getValue() == null){
                                    continue;
                                }
                                ModifyAction.setReverseNestedValue(item.getValue(), (IBENodeEntityContext)be.getBEContext());
                            }
                        }
                    }
                }
            }
        }
    }
}
