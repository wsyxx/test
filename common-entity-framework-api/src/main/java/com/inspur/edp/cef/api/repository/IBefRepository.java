package com.inspur.edp.cef.api.repository;

import com.inspur.edp.cef.api.authority.AuthorityInfo;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.RetrieveFilter;
import com.inspur.edp.cef.entity.entity.IEntityData;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author: wangmj
 * @date: 2025/3/17
 * @Description:
 **/
public interface IBefRepository {
    /**
     * 创建主表对象
     *
     * @return
     */
    IEntityData createObjectData();

    /**
     * 创建指定子表对象
     *
     * @param entityCode
     * @return
     */
    IEntityData createChildObjectData(String entityCode);

    /**
     * 根据过滤条件和权限查询主表数据
     *
     * @param entityFilter
     * @return
     */
    List<IEntityData> query(EntityFilter entityFilter);

    /**
     * 根据过滤条件和权限查询指定实体数据
     * @param entityCode
     * @param filter
     * @return
     */
    java.util.List<IEntityData> query(String entityCode, EntityFilter filter);

    /**
     * 检索指定数据ID的主表数据
     *
     * @param dataId
     * @return
     */
    IEntityData retrieve(String dataId) throws SQLException;

    /**
     * 根据检索条件检索指定ID的主表数据
     *
     * @param dataId
     * @param retrieveFilter
     * @return
     */
    IEntityData retrieve(String dataId, RetrieveFilter retrieveFilter);

    /**
     * 批量检索
     *
     * @param dataIds
     * @return
     */
    List<IEntityData> retrieve(List<String> dataIds) throws SQLException;

    /**
     * 根据指定的检索条件批量检索主表
     *
     * @param dataIds
     * @param retrieveFilter
     * @return
     */
    List<IEntityData> retrieve(List<String> dataIds, RetrieveFilter retrieveFilter);

    /**
     * 保存数据
     *
     * @param data
     * @return
     */
    int save(IEntityData data);

    /**
     * 批量保存数据
     *
     * @param datas
     */
    void save(List<IEntityData> datas);

    /**
     * 删除指定主表数据
     *
     * @param dataId
     * @return
     */

    int delete(String dataId);

    /**
     * 批量删除指定主表数据
     *
     * @param dataIds
     * @return
     */

    void delete(List<String> dataIds);

}
