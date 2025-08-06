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

import com.inspur.edp.bef.core.session.distributed.close.SessionRelationBizCacheManger;
import com.inspur.edp.bef.core.session.storage.FuncSessionStorageFactory;
import com.inspur.edp.commonmodel.core.session.SessionConfigService;
import com.inspur.edp.commonmodel.core.session.properties.StateMode;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import io.iec.edp.caf.lock.service.api.api.DistributedLock;
import io.iec.edp.caf.lock.service.api.api.DistributedLockFactory;
import lombok.SneakyThrows;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@DisallowConcurrentExecution
public class SessionCacheCheckInSys implements Job {

    private static final int ExpirationTime = 10;
    private static final String lockId = "bef:runtime_sessionCacheCheck_lock";
    private static final Duration lockTimeOut = Duration.ofMinutes(9);
    private static final Duration waiteLockTime = Duration.ZERO;
    private static final Logger logger = LoggerFactory.getLogger(SessionCacheCheckInSys.class);

    static void startCleanerScheduler() {
        boolean sys = FuncSessionUtil.msuEnabled("Sys");
        boolean redis = FuncSessionUtil.redisEnabled();
        if (sys && redis) {
            FuncSessionUtil
                    .startScheduler(SessionCacheCheckInSys.class, "SessionCacheCheckInSys", ExpirationTime, 1);
        } else {
            logger.warn("SessionCacheCheckInSys定时任务未启动:sys-" + sys + ";redis-" + redis);
        }
    }

    private static synchronized void cleanTokenInRedis() {
        Set<String> tokenIds = SessionRelationBizCacheManger.getInstance().getHashKeySet();
        if (tokenIds == null || tokenIds.isEmpty()) {
            return;
        }

        List<String> removeIds = FuncSessionUtil.isTokenExpired(tokenIds);
        if (removeIds == null || removeIds.isEmpty()) {
            return;
        }

        boolean isRemoteStorage = isFuncSessionRemoteStorage();

        int failedCount = 0;
        Throwable lastError = null;
        for (String removeId : removeIds) {
            try {
                if (isRemoteStorage) {
                    removeFuncSessionStorageByToken(removeId);
                }
                SessionRelationBizCacheManger.getInstance().evict(removeId);
            } catch (Throwable t) {
                failedCount++;
                lastError = t;
            }
        }
        if (failedCount > 0) {
            logger.error("sys定时任务内部失败次数" + failedCount, lastError);
        }
    }

    /**
     * 移除Redis中存储的FuncSession
     */
    private static void removeFuncSessionStorageByToken(String tokenId) {
        List<String> sessionWithSuIds = SessionRelationBizCacheManger.getInstance().getSessionRelation(tokenId);
        if (sessionWithSuIds == null || sessionWithSuIds.isEmpty()) {
            return;
        }
        for (String sessionWithSuId : sessionWithSuIds) {
            String sessionId = FuncSessionUtil.getSessionIdBySplit(sessionWithSuId);
            FuncSessionStorageFactory.getStorage().remove(sessionId);
        }
    }

    /**
     * FuncSession是否在Redis中存储
     */
    private static boolean isFuncSessionRemoteStorage() {
        SessionConfigService sessionConfigService = SpringBeanUtils.getBean(SessionConfigService.class);
        return sessionConfigService.get().getSessionState().getMode() != StateMode.InProc;
    }

    @SneakyThrows
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        DistributedLock innerLock = null;
        try {
            innerLock = SpringBeanUtils.getBean(DistributedLockFactory.class).tryCreateLock(waiteLockTime, lockId, lockTimeOut);
            if (!innerLock.isAcquired()) {
                logger.info("SessionCacheCheckInSys-其他负载正在执行定时任务");
                return;
            }
            logger.info("SessionCacheCheckInSys-执行过期清理定时任务");
            cleanTokenInRedis();
        } catch (Throwable r) {
            logger.error("sys定时任务执行失败一次", r);
        } finally {
            if (innerLock != null && innerLock.isAcquired()) {
                innerLock.close();
            }
        }
    }

}
