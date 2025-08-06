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

package com.inspur.edp.cef.core.rootmanager;

import com.inspur.edp.cef.api.dataType.entity.ICefRootEntity;
import com.inspur.edp.cef.api.rootManager.ICefRootManager;
import com.inspur.edp.cef.api.rootManager.IRootEntityCacheManager;
import com.inspur.edp.cef.api.session.ICefSession;
import com.inspur.edp.cef.api.session.ICefSessionItem;
import com.inspur.edp.cef.core.exception.ExceptionCode;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.cef.entity.exception.CefRuntimeBaseException;

import java.util.*;

public class BaseRootEntityCacheManager implements IRootEntityCacheManager {

    protected ICefRootManager rootMgr;
    ///#region 字段
    private cefReadWriteLock rwl;
    private java.util.Map<String, ICefRootEntity> rootEntities;
    private String entityType;

    //BizEntityCache和FuncSession解绑定，单向关联
    protected BaseRootEntityCacheManager(String entityType, ICefRootManager rootMgr, ICefSession session) {
        DataValidator.checkForEmptyString(entityType, "entityType");
        //DataValidator.checkForNullReference(session, "session");
        //DataValidator.checkForNullReference(rootMgr, "rootMgr");

        this.entityType = entityType;
        this.rootMgr = rootMgr;
    }

    private cefReadWriteLock readerWriterLockSlim() {
        if (rwl == null)
            rwl = new cefReadWriteLock();
        return rwl;
    }

    /**
     * BizEntityCacheManager已经和FuncSession解耦，使用单独变量（实现类重写方法）存储BusinessEntity对象，不借助FunSession了
     * @return
     */
    protected java.util.Map<String, ICefRootEntity> getDicBE() {
        return rootEntities;
    }

    public final ICefRootEntity getEntity(String dataId) {
        return getEntityWithLock(dataId);
    }

    @Override
    public ICefRootEntity getEntity(String dataId, boolean putDatatoCache) {
        return getEntityWithLock(dataId, putDatatoCache);
    }

    @Deprecated
    public final java.util.ArrayList<ICefRootEntity> getEntities(java.util.ArrayList<String> ids) {
        return getEntities(ids, true);
    }

    @Override
    public ArrayList<ICefRootEntity> getEntities(ArrayList<String> ids, boolean putDatatoCache) {
        Objects.requireNonNull(ids, "ids");
        java.util.ArrayList<ICefRootEntity> list = new java.util.ArrayList<ICefRootEntity>(ids.size());
        for (String id : ids) {
            list.add(getEntityWithLock(id, putDatatoCache));
        }
        return list;
    }

    public final Map<String, ICefRootEntity> getEntities(List<String> ids) {
        Objects.requireNonNull(ids, "ids");
        HashMap<String, ICefRootEntity> result = new HashMap<>(ids.size());
        for (String id : ids) {
            result.put(id, getEntityWithLock(id));
        }
        return result;
    }

    public final java.util.ArrayList<ICefRootEntity> getAllEntities() {
        readerWriterLockSlim().enterUpgradeableReadLock();
        try {
            return new java.util.ArrayList<ICefRootEntity>(getDicBE().values());
        } finally {
            readerWriterLockSlim().exitUpgradeableReadLock();
        }
    }

    public final void clearEntities() {
        readerWriterLockSlim().enterWriteLock();
        try {
            getDicBE().clear();
        } finally {
            readerWriterLockSlim().exitWriteLock();
        }
    }

    private ICefRootEntity getEntityWithLock(String id) {
        return getEntityWithLock(id, true);
    }

    private ICefRootEntity getEntityWithLock(String dataId, boolean putDatatoCache) {
        //①加读锁，第一次读取；
        readerWriterLockSlim().enterUpgradeableReadLock();
        try {
            ICefRootEntity be = innerGetEntity(dataId);
            if (be == null) {
                try {
                    //②未获取到，提升为写锁，第二次读取；
                    readerWriterLockSlim().enterWriteLock();
                    be = innerGetEntity(dataId);
                    if (be == null) {
                        //③未获取到，初始化实体，新增至BEFunSession的实体字典；
                        be = createNewEntity(dataId);
                        if (!putDatatoCache) {
                            return be;
                        }
                        addEntity(dataId, be);

                    }
                } finally {
                    readerWriterLockSlim().exitWriteLock();
                }

            }
            return be;
        } finally {
            if (readerWriterLockSlim().isUpgradeableReadLockHeld()) {
                readerWriterLockSlim().exitUpgradeableReadLock();
            }
        }
    }

    private ICefRootEntity createNewEntity(String id) {
        return rootMgr.createEntity(id);
    }

    private ICefRootEntity innerGetEntity(String id) {
        ICefRootEntity be = getDicBE().get(id);
        return be;
    }

    private void addEntity(String id, ICefRootEntity be) {
        getDicBE().put(id, be);
    }

    public void deleteEntity(String entityId) {
        getDicBE().remove(entityId);
    }
}
