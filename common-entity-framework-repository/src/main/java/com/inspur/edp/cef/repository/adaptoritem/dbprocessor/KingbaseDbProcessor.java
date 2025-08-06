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

package com.inspur.edp.cef.repository.adaptoritem.dbprocessor;

import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.readerWriter.ICefReader;
import com.inspur.edp.cef.entity.entity.EntityDataPropertyValueUtils;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.dataaccess.DbType;
import org.hibernate.jpa.TypedParameterValue;
import org.hibernate.type.StandardBasicTypes;

import javax.persistence.Query;
import javax.persistence.TemporalType;
import java.sql.Blob;
import java.sql.SQLException;
import java.util.Date;

public class KingbaseDbProcessor extends DbProcessor {

    @Override
    protected void buildNClobParameter(Query query, int i, DbParameter param) {
        if (CAFContext.current.getDbType() == DbType.Oscar || CAFContext.current.getDbType() == DbType.Kingbase) {
            query.setParameter(i, new TypedParameterValue(StandardBasicTypes.TEXT, param.getValue()));
        } else {
            query.setParameter(i, new TypedParameterValue(StandardBasicTypes.NTEXT, param.getValue()));
        }
    }

    @Override
    protected void buildDateTimeParameter(Query query, int i, DbParameter param) {
        if (CAFContext.current.getDbType() == DbType.Oscar) {
            if (param.getValue() == null) {
                query.setParameter(i, (Date) param.getValue(), TemporalType.DATE);
            } else {
                query.setParameter(i, Date.from(((Date) param.getValue()).toInstant()), TemporalType.DATE);
            }
        } else {
            query.setParameter(i, (Date) param.getValue(), TemporalType.DATE);
        }
    }

    @Override
    public String getStringValue(ICefReader reader, String propName) {
        Object obj = reader.readValue(propName);
        if (obj == null) {
            return EntityDataPropertyValueUtils.getStringPropertyDefaultValue();
        } else if (obj.toString().toLowerCase().contains("oracle.sql.clob")) {
            return getClobValue(reader, propName);
        }
        return obj.toString();
    }
}
