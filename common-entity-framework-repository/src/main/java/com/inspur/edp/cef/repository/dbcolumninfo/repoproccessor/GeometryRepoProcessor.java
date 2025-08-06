package com.inspur.edp.cef.repository.dbcolumninfo.repoproccessor;

import com.inspur.edp.cef.api.repository.readerWriter.ICefReader;
import com.inspur.edp.cef.repository.adaptoritem.dbprocessor.DbProcessor;
import com.inspur.edp.cef.repository.dbcolumninfo.DbColumnInfo;
import com.inspur.edp.cef.spi.repository.IAdaptorItem;

/**
 *
 */
public class GeometryRepoProcessor extends AbstractRepoPrcessor {

    @Override
    public Object readProperty(DbColumnInfo dbColumnInfo, DbProcessor dbProcessor,
                               IAdaptorItem adaptorItem, ICefReader reader) {
        return dbProcessor.getGeometryValue(reader, dbColumnInfo.getColumnName());
    }



    @Override
    public Object getPersistenceValue(DbColumnInfo dbColumnInfo, Object value) {
        return dbColumnInfo.getTypeTransProcesser().transType(value);
    }
}