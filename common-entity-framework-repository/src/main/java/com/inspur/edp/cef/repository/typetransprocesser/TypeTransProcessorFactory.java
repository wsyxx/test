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

package com.inspur.edp.cef.repository.typetransprocesser;

import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.api.repository.ITypeTransProcesser;
import com.inspur.edp.cef.entity.entity.FieldType;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.ComplexUdtPropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.DataTypePropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.EnumPropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.SimpleEnumUdtPropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.SimpleUdtPropertyInfo;

public final class TypeTransProcessorFactory {
    public static ITypeTransProcesser getTypeTransProcessor(DataTypePropertyInfo dataTypePropertyInfo) {
        if (dataTypePropertyInfo==null) {
            throw new IllegalArgumentException("dataTypePropertyInfo cannot be null");
        }

        Object objectInfo = dataTypePropertyInfo.getObjectInfo();
        if (objectInfo instanceof EnumPropertyInfo || objectInfo instanceof SimpleEnumUdtPropertyInfo) {
            EnumPropertyInfo enumPropertyInfo;
            if (dataTypePropertyInfo.getObjectInfo() instanceof EnumPropertyInfo)
                enumPropertyInfo = (EnumPropertyInfo) dataTypePropertyInfo.getObjectInfo();
            else {
                enumPropertyInfo = ((SimpleEnumUdtPropertyInfo) dataTypePropertyInfo.getObjectInfo()).getEnumInfo();
            }
            if (enumPropertyInfo.getRepoType() == null) {
                switch (dataTypePropertyInfo.getDbDataType()) {
                    case Int:
                        return Enum2IntProcesser.getInstacne(getEnumPropertyInfoClass(dataTypePropertyInfo), enumPropertyInfo);
                    case VarChar:
                    case NVarChar:
                        return Enum2VarcharProcesser.getInstance(enumPropertyInfo);
                }
            } else {
                switch (enumPropertyInfo.getRepoType()) {
                    case Index:
                    case Code:
                        return Enum2IntProcesser.getInstacne(getEnumPropertyInfoClass(dataTypePropertyInfo), enumPropertyInfo);
                    case StringIndex:
                        return Enum2VarcharProcesser.getInstance(enumPropertyInfo);
                }
            }
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5068, dataTypePropertyInfo.getDbDataType().toString());
        }
        if (objectInfo instanceof SimpleUdtPropertyInfo) {
            return getTransPropcessorByFieldType(dataTypePropertyInfo.getPropertyName(),
                    ((SimpleUdtPropertyInfo) dataTypePropertyInfo.getObjectInfo()).getFieldType(),
                    dataTypePropertyInfo.getDbDataType());
        }
        if (objectInfo instanceof ComplexUdtPropertyInfo) {
            return getTransPropcessorByFieldType(dataTypePropertyInfo.getPropertyName(), FieldType.Text, GspDbDataType.Clob);
        }
        ITypeTransProcesser typeTransProcesser = getTransPropcessorByFieldType(dataTypePropertyInfo.getPropertyName(), dataTypePropertyInfo.getFieldType(), dataTypePropertyInfo.getDbDataType());
        return typeTransProcesser;
    }

    private static ITypeTransProcesser getTransPropcessorByFieldType(String propertyName, FieldType fieldType, GspDbDataType dbDataType) {
        switch (fieldType) {
            case String:
                if (dbDataType == GspDbDataType.Int) {
                    return Varchar2IntTransProcesser.getInstance();
                } else if (dbDataType == GspDbDataType.Long) {
                    return Varchar2LongTransProcesser.getInstance();
                }
                return VarcharTransProcesser.getInstacne();
            case Text:
                return ClobTransProcesser.getInstacne();
            case Integer:
                if (dbDataType == GspDbDataType.Int) {
                    return IntTransProcesser.getInstacne();
                }
                break;
            case Decimal:
                if (dbDataType == GspDbDataType.Decimal) {
                    return DecimalTransProcesser.getInstacne();
                }
                break;
            case Boolean:
                if (dbDataType == GspDbDataType.Int) {
                    return Bool2IntProcesser.getInstacne();
                }
                if (dbDataType == GspDbDataType.Char) {
                    return Bool2CharProcesser.getInstacne();
                }
                if (dbDataType == GspDbDataType.Boolean) {
                    return BoolTransProcesser.getInstacne();
                }
                break;
            case Date:
            case DateTime:
                return DateTimeTransProcesser.getInstacne();
            case Binary:
                return BinaryTransProcesser.getInstacne();
            case Geometry:
                return GeometryTransProcesser.getInstacne();
        }

        String errorMsg[] = new String[]{propertyName, String.valueOf(fieldType), (dbDataType == null ? "null" : dbDataType.toString())};
        throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5069, false, errorMsg);
    }

    private static Class getEnumPropertyInfoClass(DataTypePropertyInfo dataTypePropertyInfo) {
        if (dataTypePropertyInfo.getObjectInfo() == null)
            throw new CefRepositoryException();
        if (dataTypePropertyInfo.getObjectInfo() instanceof EnumPropertyInfo) {
            return ((EnumPropertyInfo) dataTypePropertyInfo.getObjectInfo()).getEnumType();
        }
        if (dataTypePropertyInfo.getObjectInfo() instanceof SimpleEnumUdtPropertyInfo) {
            return ((SimpleEnumUdtPropertyInfo) dataTypePropertyInfo.getObjectInfo()).getEnumInfo().getEnumType();
        }
        throw new CefRepositoryException();
    }
}
