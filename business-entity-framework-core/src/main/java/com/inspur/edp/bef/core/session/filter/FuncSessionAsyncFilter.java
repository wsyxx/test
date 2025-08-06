package com.inspur.edp.bef.core.session.filter;

import com.inspur.edp.bef.api.be.IBENodeEntityContext;
import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.core.action.modify.ModifyAction;
import com.inspur.edp.bef.core.be.BEManagerContext;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.BEFuncSessionBase;
import com.inspur.edp.bef.core.session.BefBizContextBuilder;
import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import com.inspur.edp.bef.core.session.storage.FuncSessionStorageFactory;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.api.session.CefSessionItem;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.commonmodel.core.session.SessionConfigService;
import com.inspur.edp.commonmodel.core.session.properties.StateMode;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.runtime.CafEnvironment;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.commons.utils.StringUtils;
import io.iec.edp.caf.lock.service.api.api.DistributedLock;
import io.iec.edp.caf.lock.service.api.api.DistributedLockFactory;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.annotation.Nullable;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;

/**
 * FuncSession还原与同步处理器。此处理器，需通过锁保证整个系统仅一个线程可以处理某个具体FuncSession、BizContext，因此需要在io.iec.edp.caf.context.filter.CAFContextFilter（同步还原BizContext）之前
 * <p>此类业务场景上依赖CAFContextFilter的实现，取SessionId的代码是照搬过来的，改动时注意影响</p>
 *
 * @author Kaixuan Shi
 * @since 2025/1/9
 */
@Order(-2147483590)// Spring还原Session后、CAF还原BizContext前
public class FuncSessionAsyncFilter extends OncePerRequestFilter {

    private final static String DEFAULT_BIZ_CONTEXT_HEADER_NAME = "X-CAF-Runtime-Context";

    private final DistributedLockFactory distributedLockFactory;
    //todo 根据是否启用去粘性，决定是否开启当前过滤器
    private boolean enableCurrentFilter = false;

    public FuncSessionAsyncFilter(DistributedLockFactory distributedLockFactory, SessionConfigService sessionConfigService) {
        this.distributedLockFactory = distributedLockFactory;
        enableCurrentFilter = sessionConfigService.get().getSessionState().getMode() != StateMode.InProc;
        if(enableCurrentFilter){
            FuncSessionStateModeManager.getInstance().setInProc(false);
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!enableCurrentFilter) {
            // 未开启，不处理
            return true;
        }
        String path = request.getRequestURI();
        String basePath = CafEnvironment.getBaseApiPath();
        // 非API请求（如：静态资源请求），不处理
        return !path.startsWith(basePath);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String bizContextId = this.getBizContextId(request);
        // 组合表单传func-inst-id共用FuncSession时的处理，靠com.inspur.edp.bef.core.session.FuncSessionManager.tryInitSessionWithToken(java.lang.String)处理
        if (StringUtils.isEmpty(bizContextId) || !bizContextId.startsWith(BefBizContextBuilder.getBefBizContextIdPrefix())) {
            // 没有、不是Bef的BizContext时，不需要请求前处理
            filterChain.doFilter(request, response);
            // 创建session的请求，结束时需要同步到存储中
            String createdSessionId = response.getHeader("BEFSessionID");
            if (!StringUtils.isEmpty(createdSessionId)) {
                // 请求未指定FuncSession，但该请求创建了FuncSession，则同步新建的FuncSession
                FuncSession latestFuncSession = FuncSessionManager.getCurrent().getFuncSession(createdSessionId);
                latestFuncSession.setVersion(latestFuncSession.getVersion() + 1);
                FuncSessionStorageFactory.getStorage().saveAndUnmarkUsing(latestFuncSession);
                latestFuncSession.setDistributed(true); //标记为分布式存储，多负载场景下由定时任务自动清理内存失效会话
            }
//            //单机验证去粘性，正式提交需移除
//            if(!StringUtils.isEmpty(bizContextId)) {
//                FuncSessionManager.getCurrent().removeSessionBucket(bizContextId);
//            }
            return;
        }


        // 分布式锁，当应用宕机时，最好能自动释放锁，以便用户重新发送请求到另一台应用处理；
        // 另外设置锁过期时间为1天，还是太长，前端请求不会持续这么久，如果有这样的请求，多发几个这样的请求后端线程就被消耗完了，所以可以再短一些
        // 分布式锁的resource，目的是保证同一FuncSession只会被整个系统的一个线程处理，前端可以传token来共用FuncSession，需要考虑
        try (DistributedLock lock = distributedLockFactory.createLock(bizContextId, Duration.ofDays(1))) {
            if (!lock.isAcquired()) {
                throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5094,bizContextId);
            }
            // 判断是否需要还原，需要时还原FuncSession，并设置或替换到FuncSessionManager中，供后续业务处理使用
            FuncSession existFuncSession = FuncSessionManager.getCurrent().getFuncSession(bizContextId);
            // 同时标记当前FuncSession正在被使用，即使标记失败，也不会影响前端再次发送请求
            FuncSessionManager.getCurrent().restoreFuncSessionFromStore(bizContextId, existFuncSession);
            // 以上步骤失败时，锁释放，当前应用未处理过该FuncSession，因此前端可以重新发请求重试。（FuncSession已被标记为占用状态时，其他请求无法重发请求）
            filterChain.doFilter(request, response);// BizContext在此行被CAF的Filter还原
            // 请求处理完后，bizContext（对应FuncSession）可能有嵌套，不再考虑
            // 后续步骤失败时，由于本次请求已处理完成，当前FuncSession不得再被继续使用，此处靠lock及FuncSession的markUsing处理
            // 根据请求进入时的bizContextId从内存获取FuncSession，有则同步到redis、数据库或其他存储中。
            //处理在请求内重新创建Befsession的场景
            String createdSessionId = response.getHeader("BEFSessionID");
            if (!StringUtils.isEmpty(createdSessionId)) {
                //不能使用CAFContext.current.getBizContext() 请求结束后，CAF清理这个上下文了
                bizContextId = createdSessionId;
            }
            FuncSession latestFuncSession = FuncSessionManager.getCurrent().getFuncSession(bizContextId);
            if (latestFuncSession != null) {
                latestFuncSession.setVersion(latestFuncSession.getVersion() + 1);
                FuncSessionStorageFactory.getStorage().saveAndUnmarkUsing(latestFuncSession);
                latestFuncSession.setDistributed(true); //标记为分布式存储，多负载场景下由定时任务自动清理内存失效会话
            } else {
                // Session被关闭，清理当前应用存储中的占用、其他应用存储中的占用、中央存储中的占用，考虑异步处理
                FuncSessionStorageFactory.getStorage().remove(bizContextId);
            }
            //FuncSessionManager.getCurrent().removeSessionBucket(bizContextId);
        }
    }

    private String getBizContextId(HttpServletRequest request){
        return request.getHeader(DEFAULT_BIZ_CONTEXT_HEADER_NAME) == null
                ? request.getHeader("SessionId")
                : request.getHeader(DEFAULT_BIZ_CONTEXT_HEADER_NAME);
    }

    private void restoreFuncSessionFromStore(String funcSessionId, @Nullable FuncSession existFuncSession) {
        FuncSession funcSession = FuncSessionStorageFactory.getStorage().getAndMarkUsing(funcSessionId, existFuncSession);
        FuncSessionManager.getCurrent().setFuncSession(funcSession);
        if (funcSession == existFuncSession) {
            return;
        }
        //处理还原的变更集，给udt变更集的data赋值。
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
