package com.inspur.edp.cef.repository.repo;

import com.inspur.edp.bef.api.lcp.ILcpFactory;
import com.inspur.edp.bef.api.lcp.IStandardLcp;
import com.inspur.edp.bef.api.repository.IBefRepositoryFactory;
import com.inspur.edp.bef.api.services.IBefSessionManager;
import com.inspur.edp.cef.api.authority.AuthorityInfo;
import com.inspur.edp.cef.api.repository.IBefRepository;
import com.inspur.edp.cef.api.repository.IRootRepository;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.RetrieveFilter;
import com.inspur.edp.cef.entity.entity.IEntityData;
import io.iec.edp.caf.commons.utils.SpringBeanUtils;
import lombok.SneakyThrows;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;


import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static javax.transaction.Transactional.TxType.REQUIRED;

/**
 * @author: wangmj
 * @date: 2025/3/17
 * @Description:
 **/
public class BefRepositoryImpl implements IBefRepository {
    private static ILcpFactory lcpFactory = null;
    private static IBefRepositoryFactory repositoryFactory = null;
    private static IBefSessionManager befSessionManager = null;
    public String getConfigId() {
        return configId;
    }

    public void setConfigId(String configId) {
        this.configId = configId;
    }

    private String configId;
    private IRootRepository rootRepository;


    public BefRepositoryImpl(){
    }

    private ILcpFactory getLcpFactory(){
        if(lcpFactory == null){
            synchronized (BefRepositoryImpl.class){
                if(lcpFactory == null){
                    lcpFactory = SpringBeanUtils.getBean(ILcpFactory.class);
                }
            }
        }
        return lcpFactory;
    }

    private IBefRepositoryFactory getReposFactory(){
        if(repositoryFactory == null){
            synchronized (BefRepositoryImpl.class){
                if(repositoryFactory == null){
                    repositoryFactory = SpringBeanUtils.getBean(IBefRepositoryFactory.class);
                }
            }
        }
        return repositoryFactory;
    }

    private IBefSessionManager getBefSessionManager(){
        if(befSessionManager == null){
            synchronized (BefRepositoryImpl.class){
                if(befSessionManager == null){
                    befSessionManager = SpringBeanUtils.getBean(IBefSessionManager.class);
                }
            }
        }
        return befSessionManager;
    }
    @Override
    public IEntityData createObjectData() {
        getBefSessionManager().createSession(Duration.ofSeconds(5));
        IStandardLcp lcp = null;
        try {
            lcp = getLcpFactory().createLcp(this.configId);
        }
        finally {
            getBefSessionManager().closeCurrentSession();
        }
        return lcp.createObjectData();
    }

    @Override
    public IEntityData createChildObjectData(String entityCode) {
        getBefSessionManager().createSession(Duration.ofSeconds(5));
        IStandardLcp lcp = null;
        try {
            lcp = getLcpFactory().createLcp(this.configId);
        }
        finally {
            getBefSessionManager().closeCurrentSession();
        }
        return lcp.createChildData(entityCode, "");
    }

    @Override
    public List<IEntityData> query(EntityFilter entityFilter) {
        return getRootRepository().query(entityFilter, null);
    }

    @Override
    public List<IEntityData> query(String entityCode, EntityFilter entityFilter) {
        return getRootRepository().query(entityCode, entityFilter, null);
    }

    @Override
    public IEntityData retrieve(String dataId) throws SQLException {
        return getRootRepository().retrieve(dataId);
    }

    @Override
    public IEntityData retrieve(String dataId, RetrieveFilter retrieveFilter) {
        return getRootRepository().retrieve(dataId, null, retrieveFilter);
    }

    @Override
    public List<IEntityData> retrieve(List<String> dataIds) throws SQLException {
        return getRootRepository().retrieve(dataIds);
    }

    @Override
    public List<IEntityData> retrieve(List<String> dataIds, RetrieveFilter retrieveFilter) {
        return getRootRepository().retrieve(dataIds, retrieveFilter);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    @SneakyThrows
    @Override
    public int save(IEntityData data) {
        return ((BaseRootRepository)getRootRepository()).saveData(data).getAffectedRowCount();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    @SneakyThrows
    public void save(List<IEntityData> datas) {
        ((BaseRootRepository)getRootRepository()).saveDatas(datas);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    @SneakyThrows
    @Override
    public int delete(String dataId) {
        return ((BaseRootRepository)getRootRepository()).delete(dataId).getAffectedRowCount();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    @SneakyThrows
    @Override
    public void delete(List<String> dataIds) {
        ((BaseRootRepository)getRootRepository()).delete(dataIds);
    }

    private IRootRepository getRootRepository(){
        return getReposFactory().createRepository(configId);
    }

}
