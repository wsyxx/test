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

package com.inspur.edp.cef.repository.adaptoritem;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.api.repository.GspDbType;
import com.inspur.edp.cef.api.repository.ITypeTransProcesser;
import com.inspur.edp.cef.api.repository.RefColumnInfo;
import com.inspur.edp.cef.api.repository.TableNameRefContext;
import com.inspur.edp.cef.api.repository.readerWriter.ICefReader;
import com.inspur.edp.cef.entity.condition.EntityFilter;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.ExpressRelationType;
import com.inspur.edp.cef.entity.condition.FieldsFilter;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.SortCondition;
import com.inspur.edp.cef.entity.dependenceTemp.DataValidator;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.entity.IMultiLanguageData;
import com.inspur.edp.cef.entity.i18n.MultiLanguageInfo;
import com.inspur.edp.cef.entity.repository.AssoVariable;
import com.inspur.edp.cef.entity.repository.DataSaveParameter;
import com.inspur.edp.cef.repository.adaptor.*;
import com.inspur.edp.cef.repository.adaptoritem.dbprocessor.DbProcessor;
import com.inspur.edp.cef.repository.adaptoritem.sqlsnippetprocessor.SqlGeneratorFactory;
import com.inspur.edp.cef.repository.adaptoritem.sqlsnippetprocessor.SqlSnippetProcessor;
import com.inspur.edp.cef.repository.assembler.AbstractDataAdapterExtendInfo;
import com.inspur.edp.cef.repository.assembler.AssoCondition;
import com.inspur.edp.cef.repository.assembler.AssociationInfo;
import com.inspur.edp.cef.repository.dac.DacSaveContext;
import com.inspur.edp.cef.repository.dac.EntityDac;
import com.inspur.edp.cef.repository.dbcolumninfo.ComplexUdtRefColumnInfo;
import com.inspur.edp.cef.repository.dbcolumninfo.DbColumnInfo;
import com.inspur.edp.cef.repository.dbcolumninfo.DbColumnInfoCollection;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import com.inspur.edp.cef.repository.repo.BaseRootRepository;
import com.inspur.edp.cef.repository.utils.DatabaseUtil;
import com.inspur.edp.cef.repository.utils.FilterUtil;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.RefDataTypePropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.UdtPropertyInfo;
import com.inspur.edp.cef.spi.entity.resourceInfo.builinImpls.CefEntityResInfoImpl;
import com.inspur.edp.cef.spi.jsonser.base.StringUtils;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.exception.ExceptionLevel;

import javax.persistence.Query;
import java.sql.SQLException;
import java.util.*;

/**
 * 据说生成型从此类继承
 */
public abstract class EntityRelationalReposAdaptor extends EntityRelationalAdaptor {

    private CefEntityResInfoImpl entityResInfo;
    private EntityDac entityDac;
    private List<AdaptorItem> adaptorItemList;
    private DbColumnInfoCollection tempContainColumns = new DbColumnInfoCollection();
    private List<AssociationInfo> extendAssociations = new ArrayList<>();
    //是关联进入，还是直接进入 并发下构造的关联columninfo 别名可能不正确
    private boolean isInitColumn = true;

    /**
     * 旧的生成代码Adaptor中，会重复定义一个tableAlias变量，所以获取需要使用getTableAlias
     */
    private String tableAlias;
    private String originTableAlias = "";
    //过滤字段查询
    private FieldsFilter fieldsFilter;

    protected EntityRelationalReposAdaptor(boolean init, EntityDac entityDac) {
        super(init);
        this.entityDac = entityDac;
    }

    public EntityRelationalReposAdaptor(boolean init, EntityDac entityDac, CefEntityResInfoImpl entityResInfo, String tableAlias) {
        this(init, entityDac);
        this.entityResInfo = entityResInfo;
        this.tableAlias = tableAlias;
        this.originTableAlias = tableAlias;
        if (this.entityResInfo.getSqlSnippetCache() == null) {
            //entiyResInfo类本身，确保针对同一个resIfo，并发的时候，获取到的getContainColumns对象是唯一的
            synchronized (this.entityResInfo.getClass()) {
                if (this.entityResInfo.getSqlSnippetCache() == null) {
                    entityResInfo.setSqlSnippetCache(new SqlSnippetCache());
                }
            }
        }
        addAdaptorItem(new BaseAdaptorItem(this, 1,this.getVars()));
    }

    public DbProcessor getDbProcessor() {
        return getSqlSnippetProcessor().getDbProcessor();
    }

    private SqlSnippetProcessor getSqlSnippetProcessor() {
        return getSqlSnippetCache().getSqlSnippetProcessor(entityDac.getGspDbtype().toString(), this);
    }


    protected String getNodeCode() {
        return entityDac.getNodeCode();
    }

    //region VersionControl
    protected String getVersionControlPropName() {
        if (entityResInfo == null)
            return "";
        return entityResInfo.getVersionControlPropertyName();
    }

    @Override
    public void setDataAdapterExtendInfos(ArrayList<AbstractDataAdapterExtendInfo> infos) {
        super.setDataAdapterExtendInfos(infos);
        extendContainColumns = new DbColumnInfoCollection();
        for (AbstractDataAdapterExtendInfo info : infos) {
            if (info.getDbColumnInfos() == null)
                continue;
            extendContainColumns.addRange(info.getDbColumnInfos());
        }
        for (AbstractDataAdapterExtendInfo info : infos) {
            if (info.getAssociationInfos() == null)
                continue;
            for (AssociationInfo associationInfo : info.getAssociationInfos()) {
                if (!extendAssociations.contains(associationInfo)) {
                    extendAssociations.add(associationInfo);
                }
            }
        }
    }

    //region TODO 应该不需要生成
    protected boolean hasPropColumnMappping() {
        return getSqlSnippetCache().getPropIndexMappingDict() != null;
    }

    protected HashMap<String, Integer> getPropertyColumnMapping() {
        return getSqlSnippetCache().getPropIndexMappingDict();
    }

    protected void setPropertyColumnMapping(HashMap<String, Integer> mapping) {
        getSqlSnippetCache().setPropIndexMappingDict(mapping);
    }

    public HashMap<String, String> getAssosPropDBMapping(String propName) {
        return ((BaseAdaptorItem) getBaseAdaptorItem()).getAssosPropDBMapping(propName);
    }

    @Override
    protected void buildLogicDeleteCondition(EntityFilter entityFilter) {
        if (!getLogicDeleteInfo().isEnableLogicDelete())
            return;
        if (entityFilter == null)
            entityFilter = new EntityFilter();
        if (entityFilter.getFilterConditions() == null) {
            ArrayList<FilterCondition> filterConditions = new ArrayList<>();
            entityFilter.setFilterConditions(filterConditions);
        }
        if (entityFilter.getFilterConditions().size() > 0) {//修改最后一个的relation符号
            entityFilter.getFilterConditions().get(0).setLbracket(entityFilter.getFilterConditions().get(0).getLbracket() + "(");
            entityFilter.getFilterConditions().get(entityFilter.getFilterConditions().size() - 1).setRbracket(entityFilter.getFilterConditions().get(entityFilter.getFilterConditions().size() - 1).getRbracket() + ")");
            entityFilter.getFilterConditions().get(entityFilter.getFilterConditions().size() - 1).setRelation(ExpressRelationType.And);
        }
        FilterCondition filterCondition = new FilterCondition();
        filterCondition.setValue("1");
        filterCondition.setFilterField(getLogicDeleteInfo().getLabelId());
        filterCondition.setCompare(ExpressCompareType.NotEqual);
        entityFilter.getFilterConditions().add(filterCondition);
    }

    @Override
    public final EntityDac getEntityDac() {
        return this.entityDac;
    }

    private String buildDefaultOrderByCondition(ArrayList<SortCondition> sortConditions) {
        StringBuilder orderByBuilder = new StringBuilder();
        if (sortConditions != null && sortConditions.size() > 0) {
            for (SortCondition orderByItem : sortConditions) {
                if (orderByBuilder.toString() != null && !orderByBuilder.toString().equals("")) {
                    orderByBuilder.append(", ");
                }
                String filedName = trans2DbColumnWithAlias(orderByItem.getSortField());
                orderByBuilder.append(orderByItem.trans2Sql(filedName));
            }
        }
        return String.valueOf(orderByBuilder);
    }

    public GspDbType getGspDbType() {
        return entityDac.getGspDbtype();
    }

    public void addAdaptorItem(AdaptorItem adaptorItem) {
        if (adaptorItemList == null)
            adaptorItemList = new ArrayList<AdaptorItem>();
        adaptorItemList.add(adaptorItem);
    }

    public AdaptorItem getBaseAdaptorItem() {
        return adaptorItemList.get(0);
    }

    public final DbColumnInfoCollection getContainColumns(boolean isInitColumn) {
        if (isInitColumn) {
            return getContainColumns();
        } else {
            return tempContainColumns;
        }
    }

    public final DbColumnInfoCollection getContainColumns() {
        return getBaseAdaptorItem().getContainColumns();
    }

    public AdaptorItem getAdaptorItem(String columnName) {
        for (AdaptorItem item : adaptorItemList) {
            if (item.getContainColumns() != null && item.getContainColumns().getCount() > 0) {
                if (item.getContainColumns().contains(columnName))
                    return item;
            }
        }
        return adaptorItemList.get(0);
    }

    public DbColumnInfoCollection getContainColumns(String columnName) {
        DbColumnInfoCollection containedColumns = new DbColumnInfoCollection();
        for (AdaptorItem item : adaptorItemList) {
            if (item.getContainColumns() != null && item.getContainColumns().getCount() > 0) {
                if (item.getContainColumns().contains(columnName))
                    containedColumns.addRange(item.getContainColumns());
            }
        }
        return containedColumns;
    }

    /**
     * 看着像是不起作用，因为执行的时候，adaptoerItemList没有内容
     */
    protected void initColumns() {
        if (adaptorItemList != null && !adaptorItemList.isEmpty()) {
            adaptorItemList.forEach(a -> a.initColumns());
        }
    }

    @Override
    protected void initAssociations() {
        if (adaptorItemList != null && !adaptorItemList.isEmpty()) {
            adaptorItemList.forEach(a -> a.initAssociations());
        }
    }

    @Override
    protected java.util.ArrayList<AssociationInfo> getAssociationInfos() {
        ArrayList<AssociationInfo> associationInfos = new ArrayList<AssociationInfo>();
        for (AdaptorItem item : adaptorItemList) {
            if (item.getAssociationInfos() != null && item.getAssociationInfos().size() > 0) {
                associationInfos.addAll(item.getAssociationInfos());
            }
        }
        if (extendAssociations.size() > 0) {
            associationInfos.addAll(extendAssociations);
        }
        return associationInfos;
    }

    protected ArrayList<FilterCondition> getDefaultFilterCondition() {
        return null;
    }

    protected ArrayList<SortCondition> getDefaultSortCondition() {
        return null;
    }

    @Override
    public ICefData createInstance(ICefReader reader) {
        return createInstance(null, reader);
    }

    public ICefData createInstance(List<String> filterFields, ICefReader reader) {
        ICefData data = this.entityDac.createInstance();
        for (AdaptorItem item : this.adaptorItemList) {
            ((BaseAdaptorItem)item).initAssociationDbMappings(getEntityResInfo());
            item.setEntityValue(reader, (IEntityData)data);
        }
        return data;
    }

    public String getPrimaryKey() {
        if (getSqlSnippetCache().getPrimaryKey() == null || ""
                .equals(getSqlSnippetCache().getPrimaryKey())) {
            for (DbColumnInfo dbColumnInfo : getContainColumns()) {
                if (dbColumnInfo.getIsPrimaryKey())
                    getSqlSnippetCache().setPrimaryKey(dbColumnInfo.getDbColumnName());
            }
        }
        return getSqlSnippetCache().getPrimaryKey();
    }

    public String getTableAlias() {
        return tableAlias;
    }

    public void setTableAlias(String value) {
        tableAlias = value;
    }

    public String getOriginTableAlias() {
        return this.originTableAlias;
    }

    public final String getWrappedOriginTableAlias() {
        if (StringUtils.isNullOrEmpty(getOriginTableAlias()))
            return "";
        return KeyWordsManager.getTableAlias(getOriginTableAlias());
    }

    //protected abstract String DefaultSort { get; }
    protected String getConfigId() {
        return entityResInfo.getModelResInfo().getConfigId();
    }

    /**
     * 生成型没有加UDT字段不能为多语的判断
     * @return
     */
    protected DbColumnInfoCollection getMultiLanguageColumnInfos() {
        //region TODO multiLanguageColumnInfos可以缓存起来，没必要每次都new
        this.multiLanguageColumnInfos = new DbColumnInfoCollection();
        //endregion
        for (DbColumnInfo col : getContainColumns()) {
            if (col.getIsMultiLang()) {
                this.multiLanguageColumnInfos.add(col);
                continue;
            }
        }
        return this.multiLanguageColumnInfos;
    }

    // region Delete
    protected final String innerGetDeleteSql() {
        if (!getSqlSnippetCache().getInnerDeleteSqlMap().containsKey(entityDac.getGspDbtype().toString())) {
            String innerGetDeleteSql = getSqlSnippetProcessor().innerGetDeleteSql();
            getSqlSnippetCache().getInnerDeleteSqlMap().put(entityDac.getGspDbtype().toString(), innerGetDeleteSql);
            return innerGetDeleteSql;
        }
        return getSqlSnippetCache().getInnerDeleteSqlMap().get(entityDac.getGspDbtype().toString());
    }

    //delete from xxx
    protected final String getDeleteSqlBatch() {
        if (!getSqlSnippetCache().getDeleteSqlBatchMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().getDeleteSqlBatch();
            getSqlSnippetCache().getDeleteSqlBatchMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getDeleteSqlBatchMap().get(entityDac.getGspDbtype().toString());
    }

    // endregion

    public final void logicDelete(List<String> ids, DataSaveParameter par) {
        DataValidator.checkForNullReference(ids, "ids");
        if (ids.isEmpty()) {
            throw new IllegalArgumentException();
        }
        for (String item : ids) {
            FilterUtil.checkInParameterForSqlInjection(item);
        }
        executeSql(formatFiscalAndMultiLang(getDeleteSqlBatch()) + getInFilter(ids), null);
    }

    // region Insert
    protected final String innerGetInsertSql() {
        if (!getSqlSnippetCache().getInnerInsertSqlMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().innerGetInsertSql();
            getSqlSnippetCache().getInnerInsertSqlMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getInnerInsertSqlMap().get(entityDac.getGspDbtype().toString());
    }

    protected String getInsertFields() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < adaptorItemList.size(); i++) {
            if (i > 0) {
                sb.append(",").append(adaptorItemList.get(i).getInsertFields(isMultiData));
            } else {
                sb.append(adaptorItemList.get(i).getInsertFields(isMultiData));
            }
        }
        return sb.toString();
    }

    private String getInsertFields(DbColumnInfoCollection columns) {
        StringBuilder fields = new StringBuilder();
        boolean contain = false;
        for (DbColumnInfo containColumn : columns) {
            if (containColumn.getIsAssociateRefElement()) {
                continue;
            }
            if (!containColumn.getIsPersistent()) {
                continue;
            }
            if (contain)
                fields.append(",");
            String dbCol = containColumn.getDbColumnName();
            if (containColumn.getIsMultiLang()) {
                dbCol = dbCol + "@Language@";
            }
            fields.append(dbCol);
            contain = true;
        }
        return fields.toString();
    }

    protected String getInsertValues(RefObject<Integer> valuesCount) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < adaptorItemList.size(); i++) {
            if (i > 0) {
                sb.append(",").append(adaptorItemList.get(i).getInsertValues(isMultiData, valuesCount));
            } else {
                sb.append(adaptorItemList.get(i).getInsertValues(isMultiData, valuesCount));
            }
        }
        return sb.toString();
    }

    private String getInsertValues(DbColumnInfoCollection columns, RefObject<Integer> valuesCount) {
        StringBuilder values = new StringBuilder();
        for (DbColumnInfo containColumn : columns) {
            if (containColumn.getIsAssociateRefElement()) {
                continue;
            }
            if (!containColumn.getIsPersistent()) {
                continue;
            }
            if (valuesCount.argvalue > 0)
                values.append(",");

            if(containColumn.getColumnType()==GspDbDataType.Geometry){
                //获取geometry字段的参数化sql
                values.append(getGeometryParameterizedSql());
            }else{
                values.append("?");
            }
            valuesCount.argvalue = valuesCount.argvalue + 1;
        }
        return values.toString();
    }

    public final String getInsertSql() {
        return getInsertSql(new RefObject<Integer>(0));
    }

    private String getInsertSql(RefObject<Integer> fieldsCount) {
        return getInnerInsertSql(new RefObject<Integer>(0)).replace("@TableName@", innerGetTableName());
    }

    private String getInnerInsertSql(RefObject<Integer> fieldsCount) {
        Objects.requireNonNull(fieldsCount);

        String insertFields = getInsertFields();
        fieldsCount.argvalue = 0;
        String insertValues = getInsertValues(fieldsCount);

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder = stringBuilder.append("INSERT INTO @TableName@  (").append(insertFields);
        if (extendContainColumns != null && extendContainColumns.getCount() > 0) {
            String extInsertFields = getInsertFields(extendContainColumns);
            //此处判断处理扩展字段全部非持久化，不拼接,
            if (extInsertFields.length() > 0) {
                stringBuilder.append(",").append(getInsertFields(extendContainColumns));
            }
        }
        stringBuilder.append(" ) Values ( ").append(insertValues);
        if (extendContainColumns != null && extendContainColumns.getCount() > 0) {
            stringBuilder.append(getInsertValues(extendContainColumns, fieldsCount));
        }
        stringBuilder.append(")");
        return stringBuilder.toString();
    }

    private String getInnerUpdateSql(RefObject<Integer> fieldsCount) {
        Objects.requireNonNull(fieldsCount);

        String insertFields = getInsertFields();
        fieldsCount.argvalue = 0;
        String insertValues = getInsertValues(fieldsCount);

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder = stringBuilder.append("INSERT INTO @TableName@  (").append(insertFields);
        if (extendContainColumns != null && extendContainColumns.getCount() > 0) {
            String extInsertFields = getInsertFields(extendContainColumns);
            //此处判断处理扩展字段全部非持久化，不拼接,
            if (extInsertFields.length() > 0) {
                stringBuilder.append(",").append(getInsertFields(extendContainColumns));
            }
        }
        stringBuilder.append(" ) Values ( ").append(insertValues);
        if (extendContainColumns != null && extendContainColumns.getCount() > 0) {
            stringBuilder.append(getInsertValues(extendContainColumns, fieldsCount));
        }
        stringBuilder.append(")");
        return stringBuilder.toString();
    }
    @Override
    public int insert(IEntityData data, DataSaveParameter par, DacSaveContext batcher) throws SQLException {
        DataValidator.checkForNullReference(data, "data");
        List<FilterCondition> filter = par.getFilterCondition(getNodeCode(), data.getID());
        if (filter != null && !filter.isEmpty()) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5039, false, data.getID());
        }
        //data默认都是实现IMultiLanguageData接口，主要是提交的变更中是否包含多语结构，形成多语信息
        isMultiData = (data instanceof IMultiLanguageData) && !((IMultiLanguageData) data)
                .getMultiLanguageInfos().isEmpty();

        String sql = getInsertSql(new RefObject<>(0));
        batcher.getJDBCExecutor().addBatch(this.getNodeCode(), formatFiscalAndMultiLang(sql, batcher), getInserParameters(data));
        return 1;
    }

    private List<DbParameter> getInserParameters(IEntityData data) {
        ArrayList<DbParameter> dbPars = new ArrayList<DbParameter>();
        if (isMultiData) {
            buildInsertParamters_MultiLanguage(data, dbPars);
        } else {
            buildInsertParamters(data, dbPars);
        }
        if (extendContainColumns != null && extendContainColumns.getCount() > 0)
            buildEXtendInsertParamters(data, dbPars);
        return dbPars;
    }

    @Override
    protected void buildInsertParamters(IEntityData entityData, ArrayList<DbParameter> dbPars) {
        //getBaseDict中的ColumnInfo和dict中的不一致，很多属性可能没有初始化，比如processor
        for (DbColumnInfo columnInfo : getContainColumns().getBaseDict().values()) {
            try{
                if (columnInfo.getIsAssociateRefElement()) {
                    continue;
                }
                if (columnInfo.isVirtual()) {
                    continue;
                }
                //todo 后续重构需要注意：旧的生成型Adaptor重写了getPersistenceValue,且DbColumnInfo也不包含getDataTypePropertyInfo
                Object value = this.getPersistenceValue(columnInfo.getColumnName(), entityData);
                Object transValue = value == null ? null : getPropertyChangeValue(columnInfo.getColumnName(), value);
                dbPars.add(buildParam(columnInfo, transValue));
            }
            catch (Exception e){
                throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5082, e, columnInfo.getColumnName(), getTableAlias());
            }
        }
    }

    public final DbParameter buildParam(String columnName, DbColumnInfo columnInfo, Object paramValue) {
        return FilterUtil.buildParam(columnName, columnInfo.getColumnType(), columnInfo, paramValue);
    }

    public final DbParameter buildParam(DbColumnInfo columnInfo, Object paramValue) {
        return FilterUtil.buildParam(columnInfo.getColumnName(), columnInfo.getColumnType(), columnInfo, paramValue);
    }

    private void buildInsertParamters_MultiLanguage(IEntityData entityData,
                                                    ArrayList<DbParameter> dbPars) {
        insertMultiIndexMap = getBaseAdaptorItem().getInsertMultiIndexMap();
        if (insertMultiIndexMap.isEmpty()) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5015);
        }
        IMultiLanguageData multiLanguageData =
                entityData instanceof IMultiLanguageData ? (IMultiLanguageData) entityData : null;
        for (Map.Entry<Integer, String> entry : insertMultiIndexMap.entrySet()) {
            String columnName = entry.getValue();
            // 多语
            if (getMultiLanguageAlias().containsKey(columnName)) {
                MultiLangColumnInfo multiLangColumnInfo = getMultiLanguageAlias().get(columnName);
                DbColumnInfo columnInfo = getContainColumns()
                        .getItem(multiLangColumnInfo.getColumnName());
                String language = multiLangColumnInfo.getLanguageInfo().getCode();
                String columnNameWithToken = multiLangColumnInfo.getColumnName()
                        + MultiLanguageInfo.MULTILANGUAGETOKEN;
                if (multiLanguageData != null && multiLanguageData.getMultiLanguageInfos()
                        .containsKey(columnNameWithToken)) {
                    Object value = multiLanguageData.getMultiLanguageInfos()
                            .get(columnNameWithToken)
                            .getPropValueMap().get(language);
                    if (columnInfo.getIsUdtElement())
                        value = getPropertyChangeValue(multiLangColumnInfo.getColumnName(), value);
                    dbPars.add(
                            buildParam(columnName, columnInfo,
                                    value));
                    continue;
                }
                if (!language.equals(CAFContext.current.getLanguage())) {
                    dbPars.add(
                            buildParam(columnName, columnInfo.getColumnType(),
                                    null));
                    continue;
                }
                // 若为当前语言，需到data中对应属性中取数,走下面的普通分支
                columnName = multiLangColumnInfo.getColumnName();
            }
            // 普通
            Object value = this.getPersistenceValue(columnName, entityData);
            Object transValue =
                    value == null ? null : getPropertyChangeValue(columnName, value);
            DbColumnInfo columnInfo = getContainColumns().getItem(columnName);
            dbPars.add(
                    buildParam(columnInfo, transValue));
        }
    }

    private void buildEXtendInsertParamters(IEntityData entityData, ArrayList<DbParameter> dbPars) {
        for (DbColumnInfo columnInfo : extendContainColumns) {
            if (columnInfo.getIsAssociateRefElement()) {
                continue;
            }
            if (!columnInfo.getIsPersistent()) {
                continue;
            }
            Object transValue = null;

            if (columnInfo.getIsUdtElement()) {
                for (AbstractDataAdapterExtendInfo info : getDataAdapterExtendInfos()) {
                    transValue = info.getUdtInsertValue(columnInfo.getColumnName(), columnInfo.getBelongElementLabel(), entityData);
                    if (transValue != null)
                        break;
                }
            } else {
                Object value = entityData.getValue(columnInfo.getColumnName());
                try{
                    transValue = columnInfo.getTypeTransProcesser().transType(value);
                }
                catch (Exception e){
                    throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5082, e, columnInfo.getColumnName(), getTableAlias());
                }
            }

            dbPars.add(buildParam(columnInfo.getColumnName(), columnInfo.getColumnType(), transValue));
        }
    }

    //endregion
    // region modify
    protected final String innerGetModifySql() {
        if (!getSqlSnippetCache().getInnerModifySqlMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().innerGetModifySql();
            getSqlSnippetCache().getInnerModifySqlMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getInnerModifySqlMap().get(entityDac.getGspDbtype().toString());
    }

    private String getModifySql() {
        return innerGetModifySql().replace("@TableName@", innerGetTableName());
    }

    protected Object getPropertyChangeValue(String key, Object value) {
        DbColumnInfo dbColumnInfo = getContainColumns().getItem(key);
        return getPropertyChangeValue(dbColumnInfo, value);
    }

    private DbColumnInfo getTempDbColumnInfo(String filedName) {
        DbColumnInfo columnInfo = null;
        columnInfo = getContainColumns().getItem(filedName);
        if (columnInfo == null) {
            if (!isInitColumn) {
                columnInfo = tempContainColumns.getItem(filedName);
            }
            if (columnInfo == null)
                columnInfo = extendContainColumns.getItem(filedName);
        } else {
            if (columnInfo.getIsAssociateRefElement() && !isInitColumn) {
                columnInfo = tempContainColumns.getItem(filedName);
            }
        }
        return columnInfo;
    }

    private String trans2DbColumnWithAlias(String filedName) {
        return trans2DbColumnWithAlias(filedName, false);
    }

    /**
     * 带别名的字段格式  表别名.数据库字段名
     *
     * @param filedName   字段名
     * @param ignoreAlias 是否忽略大小写
     * @return
     */
    protected final String trans2DbColumnWithAlias(String filedName, boolean ignoreAlias) {
        filedName = DatabaseUtil.getColumnName(filedName);
        if (!(getContainColumns().contains(filedName) || tempContainColumns.contains(filedName)) && (extendContainColumns == null || !extendContainColumns.contains(filedName))) {

            StringBuilder sb = new StringBuilder();
            sb.append("当前BE[v2]:" + getWrappedTableAlias() + " configId:" + getConfigId() + " 忽略大小写:" + ignoreAlias);
            sb.append("\r\n");
            sb.append("包含列信息{{");
            for (DbColumnInfo dbColumnInfo : getContainColumns()) {
                sb.append(dbColumnInfo.getColumnName() + ",");
            }
            sb.append("}}");
            logger.error("未找到字段" + filedName + "，请确认字段名称是否输入正确，或关联引用字段是否已经获取");
            logger.error(sb.toString());
            //再换种方式比较一次？
            for (DbColumnInfo columnInfo : getContainColumns()) {
                if (columnInfo.getColumnName().toLowerCase().equals(filedName.toLowerCase())) {
                    logger.error("找到字段" + filedName + "");
                }
            }
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5027, false, getTableAlias(), filedName);
        }
        DbColumnInfo columnInfo = null;
        columnInfo = getContainColumns().getItem(filedName);
        if (columnInfo == null) {
            if (!isInitColumn) {
                columnInfo = tempContainColumns.getItem(filedName);
            }
            if (columnInfo == null)
                columnInfo = extendContainColumns.getItem(filedName);
        } else {
            if (columnInfo.getIsAssociateRefElement() && !isInitColumn) {
                columnInfo = tempContainColumns.getItem(filedName);
            }
        }
        if (columnInfo.getIsAssociateRefElement()) {
            return getAssociateDbColumnName(columnInfo);
        }

        String dbName = ignoreAlias ? columnInfo.getDbColumnName()
                : getWrappedTableAlias() + "." + columnInfo.getDbColumnName();
        if (columnInfo.getIsMultiLang()) {
            dbName = dbName + "@Language@";
        }
        return dbName;
    }

    protected final String getGetDataByIdsSql() {
        if (!getSqlSnippetCache().getGetDataByIdsSqlMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().getGetDataByIdsSql();
            getSqlSnippetCache().getGetDataByIdsSqlMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getGetDataByIdsSqlMap().get(entityDac.getGspDbtype().toString());
    }


    /**
     * 替换sql:SELECT %1$s FROM %2$s WHERE mainTable.id = %3$s
     * @return
     */
    protected final String getGetDataByIdSql() {
//        adaptor.getContainColumns().getPrimaryKey().getDbColumnName()
        String retrieveSql = SqlGeneratorFactory.getSqlProcessor(getGspDbType()).getRetrieveSql();
        return String.format(retrieveSql, "%1$s", "%2$s", getTableAlias() + "." + getContainColumns().getPrimaryKey().getDbColumnName(), "%3$s");
    }

    protected AdaptorSqlCache getAdaptorSqlCache() {
        return getSqlSnippetCache().getAdaptorSqlCache();
    }

    protected SqlSnippetCache getSqlSnippetCache() {
        return (SqlSnippetCache) entityResInfo.getSqlSnippetCache();
    }

    public boolean getIsChild() {
        return false;
    }

    @Override
    public final String getParentJoin() {
        if (!getSqlSnippetCache().getParentJoinMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().parentJoin();
            getSqlSnippetCache().getParentJoinMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getParentJoinMap().get(entityDac.getGspDbtype().toString());
    }

    @Override
    protected Query buildQueryManager(String sqlText, List<DbParameter> parameters) {
        Query query = getDbProcessor().buildQueryManager(this.getEntityManager(), sqlText, parameters);
        return query;
    }

    @Override
    protected final String getJoinTableName() {
        if (!getSqlSnippetCache().getJoinTableNameMap().containsKey(entityDac.getGspDbtype().toString())) {
            String sql = getSqlSnippetProcessor().getJoinTableName();
            getSqlSnippetCache().getJoinTableNameMap().put(entityDac.getGspDbtype().toString(), sql);
            return sql;
        }
        return getSqlSnippetCache().getJoinTableNameMap().get(entityDac.getGspDbtype().toString());
    }

    @Override
    public String getTableNameByColumns(HashMap<String, String> columns, String keyColumnName, RefObject<String> keyDbColumnName, ArrayList<String> tableAlias) {
        //跟之前一致。
        ArrayList<String> keys1 = new ArrayList<>();
        for (String key : columns.keySet()
        ) {
            keys1.add(key);
        }
        ArrayList<AssociationInfo> associations = getAssociationInfos(keys1);
        String tableName = getTableNamesWithAssociationInfo(associations, tableAlias);
        keyDbColumnName.argvalue = trans2DbColumnWithAlias(keyColumnName);

        String[] keys = keys1.toArray(new String[]{});
        for (int i = 0; i < keys.length; i++) {
            columns.put(keys[i], trans2DbColumnWithAlias(keys[i]));
        }
        return tableName;
    }

    /**
     * 要求关联字段的拼接，在这里进行 把带出字段放在后面。。
     *
     * @param columns
     * @param keyColumnName
     * @param keyDbColumnName
     * @param tableAlias
     * @return
     */
    @Override
    public String getTableNameByRefColumns(HashMap<String, RefColumnInfo> columns, String keyColumnName, RefObject<String> keyDbColumnName, ArrayList<String> tableAlias) {
        //跟之前一致。
        isInitColumn = false;
        ArrayList<AssociationInfo> associations = getAssociationInfos(columns);
        String tableName = getTableNamesWithAssociationInfo(associations, tableAlias);
        keyDbColumnName.argvalue = trans2DbColumnWithAlias(keyColumnName);

        List<String> keys = new ArrayList<String>();
        for (String key : columns.keySet()) {
            keys.add(key);
        }
        for (int i = 0; i < keys.size(); i++) {
            if (isColumnExists(keys.get(i))) {
                RefColumnInfo tempVar = new RefColumnInfo();
                tempVar.setColumnName(trans2DbColumnWithAlias(keys.get(i)));
                DbColumnInfo tempDbColumnInfo = getTempDbColumnInfo(keys.get(i));
                tempVar.setTransProcesser(tempDbColumnInfo.getTypeTransProcesser());
                tempVar.setColumnType(tempDbColumnInfo.getColumnType());
                tempVar.setVirtual(tempDbColumnInfo.isVirtual());
                tempVar.setFieldReposExtendConfigClassImpl(tempDbColumnInfo.getFieldReposExtendConfigClassImpl());
                tempVar.setFieldReposExtendConfigId(tempDbColumnInfo.getFieldReposExtendConfigId());
                columns.put(keys.get(i), tempVar);
            } else {
                columns.remove(keys.get(i));
            }
        }
        return tableName;
    }

    public String getTableNameByRefColumns(TableNameRefContext tableNameRefContext) {
        if (!StringUtils.isNullOrEmpty(tableNameRefContext.getRefTableAlias())) {
            setTableAlias(tableNameRefContext.getRefTableAlias());
        }
        isInitColumn = false;
        ArrayList<AssociationInfo> associations = getAssociationInfos(tableNameRefContext.getColumns());
        String tableName = getTableNamesWithAssociationInfo(associations, tableNameRefContext.getTableAlias());
        tableNameRefContext.getKeyDbColumnName().argvalue = trans2DbColumnWithAlias(tableNameRefContext.getKeyColumnName());

        List<String> keys = new ArrayList<String>();
        for (String key : tableNameRefContext.getColumns().keySet()) {
            keys.add(key);
        }
        for (int i = 0; i < keys.size(); i++) {
            if (isColumnExists(keys.get(i))) {
                RefColumnInfo tempVar = new RefColumnInfo();
                tempVar.setColumnName(trans2DbColumnWithAlias(keys.get(i)));
                DbColumnInfo tempDbColumnInfo = getTempDbColumnInfo(keys.get(i));
                tempVar.setTransProcesser(tempDbColumnInfo.getTypeTransProcesser());
                tempVar.setColumnType(tempDbColumnInfo.getColumnType());
                tempVar.setVirtual(tempDbColumnInfo.isVirtual());

                tempVar.setFieldReposExtendConfigClassImpl(tempDbColumnInfo.getFieldReposExtendConfigClassImpl());
                tempVar.setFieldReposExtendConfigId(tempDbColumnInfo.getFieldReposExtendConfigId());
                tableNameRefContext.getColumns().put(keys.get(i), tempVar);
            } else {
                tableNameRefContext.getColumns().remove(keys.get(i));
            }
        }
        return tableName;
    }

    /**
     * 给定的列名在当前节点是否存在
     * 兼容部分场景查询报错的问题
     *
     * @param filedName
     * @return
     */
    private boolean isColumnExists(String filedName) {
        if (!(getContainColumns().contains(filedName) || tempContainColumns.contains(filedName)) && (extendContainColumns == null || !extendContainColumns.contains(filedName))) {
            return false;
        }
        return true;
    }


    private ArrayList<AssociationInfo> getAssociationInfos(ArrayList<String> columns) {
        ArrayList<AssociationInfo> associations = new ArrayList<AssociationInfo>();
        for (String columnItem : columns) {
            if (!getContainColumns().contains(columnItem) || getContainColumns().getItem(columnItem).getIsAssociateRefElement()) {
                AssociationInfo assoInfo = findInAssociationInfos(columnItem);
                if (associations.contains(assoInfo)) {
                    associations.add(assoInfo);
                }
            }

            if (getContainColumns().contains(columnItem) && getContainColumns().getItem(columnItem).getIsAssociation()) {
                AssociationInfo assoInfo = getAssociation(columnItem);
                if (associations.contains(assoInfo)) {
                    associations.add(assoInfo);
                }
            }
        }
        return associations;
    }

    private AssociationInfo findInAssociationInfos(String columnName) {
        for (AssociationInfo associationInfo : getAssociationInfos()) {
            if (associationInfo.getRefColumns().containsKey(columnName)) {
                return associationInfo;
            }
        }
        return null;
    }


    private String getTableNamesWithAssociationInfo(ArrayList<AssociationInfo> associations, ArrayList<String> tableAlias) {
        //
        if (tableAlias == null || tableAlias.size() == 0) {
            tableAlias = new ArrayList<String>();
            addTableAlias(tableAlias);
        } else {
            if (StringUtils.isNullOrEmpty(this.originTableAlias)) {
                this.originTableAlias = getTableAlias();
            }
            setTableAlias(getTableAlias4Association(tableAlias));
        }
        if (associations == null || associations.size() < 1) {
            return getTableName();
        }
        TableNameInfo tableNameInfo = buildTableNamesWithAssociationInfoNew(associations, tableAlias, getTableName());
        return tableNameInfo.getFullTableName();
    }

    @Override
    protected TableNameInfo buildTableNamesWithAssociationInfoNew(ArrayList<AssociationInfo> associations, ArrayList<String> tableAlias, String baseTableName) {
        TableNameInfo tableNameInfo = new TableNameInfo();
        StringBuilder queryTables = new StringBuilder();
        tableNameInfo.setMainTableName(baseTableName);
        for (AssociationInfo associationInfo : associations) {
            if (associationInfo == null)
                continue;
            HashMap<String, RefColumnInfo> associationColumns = new HashMap<String, RefColumnInfo>();
            if (associationInfo != null) {
                for (Map.Entry<String, String> item :
                        associationInfo.getRefColumns().entrySet()) {
                    associationColumns.put(item.getValue(), new RefColumnInfo());
                }
            }

            if (getConfigId().equals(associationInfo.getConfigId()) && getNodeCode() == associationInfo.getNodeCode()) {
                queryTables.append(getCurrentAssoTableName(associationInfo, tableAlias, associationColumns));
                continue;
            }
            String targetDbColumnName = "";
            associationInfo.getRefRepository().initParams(getPars());
            RefObject<String> tempRef_targetDbColumnName = new RefObject<String>(targetDbColumnName);
            TableNameRefContext tableNameRefContext = new TableNameRefContext();
            tableNameRefContext.setColumns(associationColumns);
            tableNameRefContext.setKeyColumnName(associationInfo.getTargetColumn());
            tableNameRefContext.setKeyDbColumnName(tempRef_targetDbColumnName);
            tableNameRefContext.setTableAlias(tableAlias);
            tableNameRefContext.setRefTableAlias(associationInfo.getRefTableAlias());

            String tableName = "";
            try {
                tableName = associationInfo.getRefRepository().getTableNameByRefColumns(associationInfo.getNodeCode(), tableNameRefContext);
            } catch (Exception ex) {
                StringBuilder sbError = new StringBuilder();
                if (associationInfo != null) {
                    sbError.append("当前BE: " + getTableAlias() + " 关联BE:" + associationInfo.getRefRepository().getClass().getName());
                    sbError.append("关联节点:[" + associationInfo.getNodeCode() + "]" + " sourceColumn:" + associationInfo.getSourceColumn() + " targetColumn:" + associationInfo.getTargetColumn());
                    sbError.append("\r\n带出字段：");
                    if (associationColumns != null && associationColumns.size() > 0) {
                        for (String item : associationColumns.keySet()) {
                            sbError.append(item + ",");
                        }
                    }
                    logger.error(sbError.toString());
                }
                throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5076, ex);
            }
            targetDbColumnName = tempRef_targetDbColumnName.argvalue;

            if (isInitColumn) {
                initAssociateColumnInfo(associationInfo, associationColumns);
            } else {
                initTempAssociateColumnInfo(associationInfo, associationColumns);
            }
            if (this.fieldsFilter != null && this.fieldsFilter.isUseFieldsCondition()) {
                if (!this.fieldsFilter.getFilterFields().contains(associationInfo.getSourceColumn())) {
                    continue;
                }
            }
            String[] tables = tableName.split(" LEFT OUTER JOIN ", 2);

            String sourceColumnName = trans2DbColumnWithAlias(associationInfo.getSourceColumn());
            queryTables.append(String.format(getJoinTableName(), tables[0], sourceColumnName, targetDbColumnName));
            buildAssoCondi(queryTables, associationInfo, targetDbColumnName, tables[0]);
            if (tables.length > 1) {
                queryTables.append(" LEFT OUTER JOIN " + tables[1]);
            }
        }
        tableNameInfo.setJoinTableName(queryTables.toString());
        return tableNameInfo;
    }
    private void buildAssoCondi(StringBuilder queryTables, AssociationInfo associationInfo, String targetDbColumnName, String tableName) {
        //todo 这个地方别名处理待验证,字段如果与数据库不一致？ 前端直接用数据库的？
        if (associationInfo.getAssoConditions() != null && associationInfo.getAssoConditions().size() > 0) {
            String targetAlias = targetDbColumnName.substring(0, targetDbColumnName.indexOf("."));
            for (AssoCondition assoCondition : associationInfo.getAssoConditions()) {
                if (StringUtils.isEmpty(assoCondition.getValue())) {
                    queryTables.append(" and " + getAssoAlias(assoCondition.getLeftNodeCode(), tableName) + "." + assoCondition.getLeftField());
                    queryTables.append(StringUtils.isEmpty(assoCondition.getOperator()) ? "=" : assoCondition.getOperator());
                    queryTables.append(getAssoAlias(assoCondition.getRightNodeCode(), targetAlias) + "." + assoCondition.getRightField());
                } else {
                    queryTables.append(" and " + getAssoAlias(assoCondition.getLeftNodeCode(), targetAlias) + "." + assoCondition.getLeftField());
                    queryTables.append(StringUtils.isEmpty(assoCondition.getOperator()) ? "=" : assoCondition.getOperator());
                    //todo wangmj 先按照字符串处理，后续结合类型处理
                    queryTables.append(" '" + assoCondition.getValue() + "' ");
                }
            }
        }
    }

    private String getAssoAlias(String nodeCode, String targetTableName) {
        if (getTableAlias().equals(nodeCode))
            return getTableAlias();
        return targetTableName;
    }

    private String getCurrentAssoTableName(AssociationInfo associationInfo, ArrayList<String> tableAlias, HashMap<String, RefColumnInfo> associationColumns) {
        String currnetAlias = getTableAlias4Association(tableAlias);
        ArrayList<AssociationInfo> associations = getAssociationInfos(associationColumns);
//        String tableName = buildTableNamesWithAssociationInfo(associations, tableAlias, innerGetTableName() + " " + currnetAlias);
        TableNameInfo tableNameInfo = buildTableNamesWithAssociationInfoNew(associations, tableAlias, innerGetTableName() + " " + currnetAlias);
        String tableName = tableNameInfo.getFullTableName();
        String keyDbColumnName = currnetAlias + "." + trans2DbColumn(associationInfo.getTargetColumn());

        ArrayList<String> keys = new ArrayList<String>();
        for (String key :
                associationColumns.keySet()) {
            keys.add(key);
        }
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            RefColumnInfo tempVar = new RefColumnInfo();
            String dbColumnName = trans2DbColumn(key);
            //防止出现多层关联 表A.表B.字段编号 的场景
            if(dbColumnName.contains(".")){
                tempVar.setColumnName(dbColumnName);
            }
            else {
                tempVar.setColumnName(currnetAlias + "." + dbColumnName);
            }

            tempVar.setTransProcesser(getContainColumns().getItem(key).getTypeTransProcesser());
            tempVar.setColumnType(getContainColumns().getItem(key).getColumnType());
            associationColumns.put(key, tempVar);
        }

        if (isInitColumn) {
            initAssociateColumnInfo(associationInfo, associationColumns);
        } else {
            initTempAssociateColumnInfo(associationInfo, associationColumns);
        }

        String sourceColumnName = trans2DbColumnWithAlias(associationInfo.getSourceColumn());
        StringBuilder queryTables = new StringBuilder();
        queryTables.append(String.format(getJoinTableName(), tableNameInfo.getMainTableName(), sourceColumnName, keyDbColumnName));
        if(!StringUtils.isNullOrEmpty(tableNameInfo.getJoinTableName())){

            queryTables.append(tableNameInfo.getJoinTableName()).append(" ");
        }
        return queryTables.toString();

    }

    private void addTableAlias(ArrayList<String> tableAlias) {
        tableAlias.add(getWrappedTableAlias());
    }

    protected void initAssociateColumnInfo(AssociationInfo associationInfo, HashMap<String, RefColumnInfo> associationColumns) {

        for (Map.Entry<String, String> refColumnItem : associationInfo.getRefColumns().entrySet()) {
            //这个地方也得加上 扩展字段集合？
            DbColumnInfo columnInfo = getContainColumns().getItem(refColumnItem.getKey());
            if (columnInfo != null) {
                RefColumnInfo refColumnInfo = associationColumns.get(refColumnItem.getValue());
                columnInfo.setDbColumnName(refColumnInfo.getColumnName());
                ITypeTransProcesser tempVar = refColumnInfo.getTransProcesser();
                columnInfo.setTypeTransProcesser((ITypeTransProcesser) ((tempVar instanceof ITypeTransProcesser) ? tempVar : null));
                columnInfo.setColumnType(refColumnInfo.getColumnType());
                columnInfo.setVirtual(refColumnInfo.isVirtual());
                columnInfo.setFieldReposExtendConfigClassImpl(refColumnInfo.getFieldReposExtendConfigClassImpl());
                columnInfo.setFieldReposExtendConfigId(refColumnInfo.getFieldReposExtendConfigId());
                associationColumns.remove(refColumnItem.getValue());
            } else {
                if (!associationColumns.containsKey(refColumnItem.getValue())) {
                    continue;
                }

                DbColumnInfo refColumnInfo = ((EntityRelationalAdaptor) (((BaseRootRepository) associationInfo.getRefRepository()).getEntityDac(associationInfo.getNodeCode()).getEntityAdaptor())).getContainColumns().getItem(refColumnItem.getValue());
                RefColumnInfo refAssocColumnInfo = associationColumns.get(refColumnItem.getValue());
                ITypeTransProcesser tempVar2 = refAssocColumnInfo.getTransProcesser();
                DbColumnInfo tempVar3 = new DbColumnInfo();
                tempVar3.setColumnName(refColumnItem.getKey());
                tempVar3.setDbColumnName(refAssocColumnInfo.getColumnName());
                tempVar3.setVirtual(refAssocColumnInfo.isVirtual());
                tempVar3.setFieldReposExtendConfigClassImpl(refAssocColumnInfo.getFieldReposExtendConfigClassImpl());
                tempVar3.setFieldReposExtendConfigId(refAssocColumnInfo.getFieldReposExtendConfigId());
                if (refColumnInfo == null) {
                    tempVar3.setTypeTransProcesser((ITypeTransProcesser) ((tempVar2 instanceof ITypeTransProcesser) ? tempVar2 : null));
                    tempVar3.setColumnType(refAssocColumnInfo.getColumnType());
                } else {
                    tempVar3.setTypeTransProcesser(refColumnInfo.getTypeTransProcesser());
                    tempVar3.setColumnType(refColumnInfo.getColumnType());
                }
                tempVar3.setIsAssociateRefElement(true);
                tempVar3.setBelongElementLabel(associationInfo.getSourceColumn());
                DbColumnInfo columnInfo2 = tempVar3;
                if (associationInfo.isExtend()) {
                    this.extendContainColumns.add(columnInfo2);
                }
                else {
                    getBaseAdaptorItem().addColumn(columnInfo2);
                }
                associationColumns.remove(refColumnItem.getValue());
            }

        }

        String refFieldCode = getRefUdtCode(associationInfo);
        Iterator<Map.Entry<String, RefColumnInfo>> iterator = associationColumns.entrySet().iterator();
//        for (Map.Entry<String, RefColumnInfo> associationColumn : associationColumns.entrySet()) {
        while(iterator.hasNext()){
            Map.Entry<String, RefColumnInfo> associationColumn = iterator.next();
            //普通关联和关联UDT的命名规则不一样，先按照原来的逻辑处理
            String columnName = associationColumn.getKey();
            RefColumnInfo refRealColumnInfo = associationColumn.getValue();
            String refColumnName = "";
            if(StringUtils.isNullOrEmpty(refFieldCode)){
                refColumnName = associationInfo.getSourceColumn() + "_" + columnName;
            }
            else {
                refColumnName = refFieldCode + "_" + columnName;
            }
            if(!associationInfo.getRefColumns().containsKey(refColumnName)){
                associationInfo.getRefColumns().put(refColumnName, columnName);
            }
            if (getContainColumns().contains(refColumnName)) {
                DbColumnInfo columnInfo = getContainColumns().getItem(refColumnName);
                columnInfo.setDbColumnName(refRealColumnInfo.getColumnName());
                ITypeTransProcesser tempVar = refRealColumnInfo.getTransProcesser();
                columnInfo.setTypeTransProcesser((ITypeTransProcesser) ((tempVar instanceof ITypeTransProcesser) ? tempVar : null));
                columnInfo.setColumnType(refRealColumnInfo.getColumnType());
                columnInfo.setFieldReposExtendConfigClassImpl(refRealColumnInfo.getFieldReposExtendConfigClassImpl());
                columnInfo.setFieldReposExtendConfigId(refRealColumnInfo.getFieldReposExtendConfigId());
                columnInfo.setVirtual(refRealColumnInfo.isVirtual());
                columnInfo.setVariableData(associationInfo.getVariableData());
                iterator.remove();
            }else {

                DbColumnInfo refColumnInfo = ((((BaseRootRepository) associationInfo.getRefRepository()).getEntityDac(associationInfo.getNodeCode()).getEntityAdaptor())).getContainColumns().getItem(columnName);
                ITypeTransProcesser tempVar2 = refRealColumnInfo.getTransProcesser();
                DbColumnInfo tempVar3 = new DbColumnInfo();
                tempVar3.setColumnName(refColumnName);
                tempVar3.setDbColumnName(refRealColumnInfo.getColumnName());
                //如果关联的是带出字段，有可能查出来的是null(因为关联的BE字段集合可能还没有初始化带出字段，特别是解析型。。)
                if (refColumnInfo == null) {
                    tempVar3.setTypeTransProcesser((ITypeTransProcesser) ((tempVar2 instanceof ITypeTransProcesser) ? tempVar2 : null));
                    tempVar3.setColumnType(refRealColumnInfo.getColumnType());
                    //关联的带出字段有可能是虚拟字段，拼接Sql的时候会根据这个过滤掉
                    tempVar3.setVirtual(refRealColumnInfo.isVirtual());
                } else {
                    tempVar3.setVirtual(refColumnInfo.isVirtual());
                    tempVar3.setFieldReposExtendConfigClassImpl(refColumnInfo.getFieldReposExtendConfigClassImpl());
                    tempVar3.setFieldReposExtendConfigId(refColumnInfo.getFieldReposExtendConfigId());
                    tempVar3.setTypeTransProcesser(refColumnInfo.getTypeTransProcesser());
                    tempVar3.setColumnType(refColumnInfo.getColumnType());
                }
                tempVar3.setIsAssociateRefElement(true);
                tempVar3.setBelongElementLabel(associationInfo.getSourceColumn());
                if (associationInfo.getAssoVariables() != null && associationInfo.getAssoVariables().size() > 0) {
                    HashMap<String, String> varMap = new HashMap<>();
                    for (AssoVariable variable : associationInfo.getAssoVariables()) {
                        varMap.put(variable.getVarCode(), variable.getVarValue());
                    }
                    tempVar3.setVariableData(varMap);
                }

                DbColumnInfo columnInfo = tempVar3;
                //如果是扩展关联
                if(associationInfo.isExtend()){
                    this.extendContainColumns.add(columnInfo);
                }
                else {
                    getContainColumns().add(columnInfo);
                }
                iterator.remove();
            }
        }
    }

    private void initTempAssociateColumnInfo(AssociationInfo associationInfo, HashMap<String, RefColumnInfo> associationColumns) {

        for (Map.Entry<String, String> refColumnItem : associationInfo.getRefColumns().entrySet()) {
            if (tempContainColumns.contains(refColumnItem.getKey())) {
                DbColumnInfo columnInfo = tempContainColumns.getItem(refColumnItem.getKey());
                RefColumnInfo refColumnInfo = associationColumns.get(refColumnItem.getValue());
                columnInfo.setDbColumnName(refColumnInfo.getColumnName());

                ITypeTransProcesser tempVar = refColumnInfo.getTransProcesser();
                columnInfo.setTypeTransProcesser((ITypeTransProcesser) ((tempVar instanceof ITypeTransProcesser) ? tempVar : null));
                columnInfo.setColumnType(refColumnInfo.getColumnType());
                columnInfo.setVirtual(refColumnInfo.isVirtual());
                columnInfo.setFieldReposExtendConfigClassImpl(refColumnInfo.getFieldReposExtendConfigClassImpl());
                columnInfo.setFieldReposExtendConfigId(refColumnInfo.getFieldReposExtendConfigId());
                associationColumns.remove(refColumnItem.getValue());
            } else {
                //TODO：改成抛异常
                if (!associationColumns.containsKey(refColumnItem.getValue())) {
                    continue;
                }
                RefColumnInfo refColumnInfo = associationColumns.get(refColumnItem.getValue());
                ITypeTransProcesser tempVar2 = refColumnInfo.getTransProcesser();
                DbColumnInfo tempVar3 = new DbColumnInfo();
                tempVar3.setColumnName(refColumnItem.getKey());
                tempVar3.setDbColumnName(refColumnInfo.getColumnName());
                tempVar3.setTypeTransProcesser((ITypeTransProcesser) ((tempVar2 instanceof ITypeTransProcesser) ? tempVar2 : null));
                tempVar3.setColumnType(refColumnInfo.getColumnType());
                tempVar3.setIsAssociateRefElement(true);
                tempVar3.setBelongElementLabel(associationInfo.getSourceColumn());
                tempVar3.setVirtual(refColumnInfo.isVirtual());
                tempVar3.setFieldReposExtendConfigClassImpl(refColumnInfo.getFieldReposExtendConfigClassImpl());
                tempVar3.setFieldReposExtendConfigId(refColumnInfo.getFieldReposExtendConfigId());
                DbColumnInfo columnInfo = tempVar3;
                if (associationInfo.isExtend()) {
                    this.extendContainColumns.add(columnInfo);
                }
                else {
                    tempContainColumns.add(columnInfo);
                }
                associationColumns.remove(refColumnItem.getValue());
            }
        }

        for (Map.Entry<String, RefColumnInfo> associationColumn : associationColumns.entrySet()) {
            DbColumnInfo tempVar4 = new DbColumnInfo();
            tempVar4.setColumnName(associationInfo.getSourceColumn() + "_" + associationColumn.getKey());
            tempVar4.setDbColumnName(associationColumn.getValue().getColumnName());
            tempVar4.setTypeTransProcesser((ITypeTransProcesser) ((associationColumn.getValue().getTransProcesser() instanceof ITypeTransProcesser) ? associationColumn.getValue().getTransProcesser() : null));
            tempVar4.setColumnType(associationColumn.getValue().getColumnType());
            tempVar4.setIsAssociateRefElement(true);
            tempVar4.setBelongElementLabel(associationInfo.getSourceColumn());
            tempVar4.setVirtual(associationColumn.getValue().isVirtual());
            tempVar4.setFieldReposExtendConfigClassImpl(associationColumn.getValue().getFieldReposExtendConfigClassImpl());
            tempVar4.setFieldReposExtendConfigId(associationColumn.getValue().getFieldReposExtendConfigId());
            DbColumnInfo columnInfo = tempVar4;
            tempContainColumns.add(columnInfo);
        }
    }

    @Override
    public Object readProperty(String propertyName, ICefReader reader) {
        ((BaseAdaptorItem)getBaseAdaptorItem()).initAssociationDbMappings(getEntityResInfo());
        return ((BaseAdaptorItem) getBaseAdaptorItem()).readProperty(propertyName, reader);
    }

    @Override
    public Object getPersistenceValue(String colName, ICefData data) {
        DbColumnInfo dbColumnInfo = getContainColumns().getItem(colName);
        if(dbColumnInfo == null){
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5023, false, getTableAlias(), colName);
        }
        if (dbColumnInfo.isUdtRefColumn()) {
            return getNestedRepository(((UdtPropertyInfo) ((ComplexUdtRefColumnInfo) dbColumnInfo).getBelongUdtPropertyInfo().getObjectInfo()).getUdtConfigId()).getPersistenceValue(((RefDataTypePropertyInfo) dbColumnInfo.getDataTypePropertyInfo()).getRefPropertyName(),
                    (ICefData) data.getValue(((ComplexUdtRefColumnInfo) dbColumnInfo).getBelongUdtPropertyInfo().getPropertyName()));
        }
        if (dbColumnInfo.getIsUdtElement()) {
            return getNestedRepository(((UdtPropertyInfo) dbColumnInfo.getDataTypePropertyInfo().getObjectInfo()).getUdtConfigId()).getPersistenceValue("",
                    (ICefData) data.getValue(dbColumnInfo.getDataTypePropertyInfo().getPropertyName()));
        }
        Object obj = null;
        try{
            obj = dbColumnInfo.getPersistenceValue(data.getValue(dbColumnInfo.getDataTypePropertyInfo().getPropertyName()));
        }
        catch (Exception ex){
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5077, ex, ExceptionLevel.Error, false, getTableAlias(), colName, getConfigId());
        }

        return obj;
    }


    public CefEntityResInfoImpl getEntityResInfo() {
        return entityResInfo;
    }
}