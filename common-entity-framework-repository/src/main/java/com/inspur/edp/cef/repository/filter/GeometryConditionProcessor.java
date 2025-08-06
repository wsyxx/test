package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.FilterConditionParameter;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import io.iec.edp.caf.commons.exception.ExceptionLevel;

import java.util.List;

/**
 * 地理信息条件处理器
 */
public class GeometryConditionProcessor extends FilterConditionProcessor {
    private static final String SRID_PLACEHOLDER = "?SRID";
    private static final String COLUMN_NAME_PLACEHOLDER = "?columnName";
    private static final String PARAM_PLACEHOLDER = "?placeHolder";

    @Override
    public String getSqlConditionSnippet() {
        prepare();

        FilterCondition filterCondition = filterContext.getFilterCondition();
        GspDbDataType dataType = filterContext.getDataType();

        //仅当数据类型为geometry时才处理
        if(dataType!= GspDbDataType.Geometry) {
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5045);
        }

        StringBuilder sb = new StringBuilder();
        sb.append(filterCondition.getLbracket());

        //对于空间类型的条件，空间函数直接记录在value中，需要替换掉占位符
        String filterValue = filterCondition.getValue();
        if(filterValue.contains(COLUMN_NAME_PLACEHOLDER)){
            filterValue = filterValue.replace(COLUMN_NAME_PLACEHOLDER, getColumnName());
        }
        if(filterValue.contains(SRID_PLACEHOLDER)){
            filterValue = filterValue.replace(SRID_PLACEHOLDER, filterContext.getSRID());
        }
        Integer paramNum = filterContext.getParamNum().argvalue;
        while (filterValue.contains("?placeHolder")) {
            filterValue = filterValue.replaceFirst("\\?placeHolder", getPlaceParam(paramNum));
            paramNum++;
        }
//        switch(filterCondition.getCompare()){
//            case ST_Contains:
//                sb.append(String.format("ST_Contains(%1$s, ST_GeomFromWKB(%2$s,%3$s))", getColumnName(), getPlaceParam(), sRID));
//                break;
//            case ST_Within:
//                sb.append(String.format("ST_Within(%1$s, ST_GeomFromWKB(%2$s,%3$s))", getColumnName(), getPlaceParam(),sRID));
//                break;
//            case ST_Intersects:
//                sb.append(String.format("ST_Intersects(%1$s, ST_GeomFromWKB(%2$s,%3$s))", getColumnName(), getPlaceParam(),sRID));
//                break;
//            case ST_DWithin:
//                sb.append(String.format("ST_DWithin(%1$s, ST_GeomFromWKB(%2$s,%3$s), %4$s)", getColumnName(), getPlaceParam(),sRID,
//                        getPlaceParam(filterContext.getParamNum().argvalue+1)));
//                break;
//            default:
//                //其它类型的，视为直接拼字符串（存储在value中）
//                sb.append(filterCondition.getValue());
//        }
        sb.append(filterValue);
        sb.append(filterContext.getFilterCondition().getRbracket());
        sb.append(trans2DbRelation(filterContext.getFilterCondition().getRelation()));

        addParameter();
        return sb.toString();
    }

    public void addParameter() {
        FilterCondition filter = filterContext.getFilterCondition();

        if (filter.getExtenalParameter() == null || filter.getExtenalParameter().size() == 0) {
            return;
        }

        List<DbParameter> parameters = filterContext.getParameters();
        RefObject<Integer> paramNum = filterContext.getParamNum();
        for (FilterConditionParameter parameter : filter.getExtenalParameter()) {
            GspDbDataType gspDbDataType = getGspDbDataType(parameter.getGspDbDataType());
            if (gspDbDataType == GspDbDataType.Geometry) {
                try {
                    Object value = filterContext.getProcesser().transType(parameter.getValue());
                    DbParameter paramItem = buildParam(filter.getFilterField() + paramNum.argvalue, gspDbDataType, value);
                    parameters.add(paramItem);
                } catch (Exception ex) {
                    throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5078, ex, ExceptionLevel.Error, false, filter.getFilterField(), filter.getValue());
                }
            } else {
                DbParameter paramItem = buildParam(filter.getFilterField() + paramNum.argvalue, gspDbDataType, parameter.getValue());
                parameters.add(paramItem);
            }
            paramNum.argvalue++;
        }
    }

    /**
     * 获取占位符参数
     *
     * @return
     */
    private String getPlaceParam(Integer paramNum) {
        boolean useNumberBinding = filterContext.isUseNumberBinding();
        String param = useNumberBinding ? " ?" + paramNum + " " : " ? ";
        return param;
    }

    private GspDbDataType getGspDbDataType(com.inspur.edp.caf.db.dbaccess.GspDbDataType dataType) {
        switch (dataType) {
            case Decimal:
                return GspDbDataType.Decimal;
            case Int:
                return GspDbDataType.Int;
            case Long:
                return GspDbDataType.Long;
            case VarChar:
                return GspDbDataType.VarChar;
            case NVarChar:
                return GspDbDataType.NVarChar;
            case DateTime:
                return GspDbDataType.DateTime;
            case Clob:
                return GspDbDataType.Clob;
            case NClob:
                return GspDbDataType.NClob;
            case Blob:
                return GspDbDataType.Blob;
            case Char:
                return GspDbDataType.Char;
            case Geometry:
                return GspDbDataType.Geometry;

        }
        return GspDbDataType.VarChar;
    }
}
