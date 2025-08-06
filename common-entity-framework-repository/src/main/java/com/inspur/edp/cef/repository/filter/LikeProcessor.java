package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.dataaccess.DbType;
import io.iec.edp.caf.commons.exception.ExceptionLevel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class LikeProcessor extends FilterConditionProcessor {
    /**
     * 获取比较符 like ?0
     * @return
     */
    @Override
    protected String getCompareAndParam(String param){
        String valueFormat = "";
        switch (filterContext.getFilterCondition().getCompare()) {
            case Like:
            case LikeStartWith:
            case LikeEndWith:
            case LikeIgnoreCase:
                valueFormat = " like " + param;
                break;
            case NotLike:
            case NotLikeStartWith:
            case NotLikeEndWith:
                valueFormat = " not like " + param;
                break;
        }
        FilterCondition filter = filterContext.getFilterCondition();
        //同时包含是否会有问题
        String filterValue = filter.getValue();
        //是否需要转义
        boolean needEscape = needEscape(filter,filterValue);
        if(needEscape) {
            //增加自定义转义符 ？0 escape '\'
            valueFormat = handleEscapeSql(valueFormat);
        }

        return valueFormat;
    }

    @Override
    protected String getColumnName() {
        GspDbDataType dataType = filterContext.getDataType();
        if (filterContext.getFilterCondition().getCompare() == ExpressCompareType.LikeIgnoreCase) {
            if (CAFContext.current.getDbType() == DbType.SQLServer && (dataType == GspDbDataType.Clob || dataType == GspDbDataType.NClob)) {
                return super.getColumnName();
            } else {
                return String.format(" lower(%1$s) ",super.getColumnName());
            }
        } else {
            return super.getColumnName();
        }
    }

    @Override
    protected void addParameter() {
        FilterCondition filter = filterContext.getFilterCondition();
        List<DbParameter> parameters = filterContext.getParameters();
        RefObject<Integer> paramNum = filterContext.getParamNum();
        GspDbDataType dataType = filterContext.getDataType();

        Object value = null;
        try{
            value = filterContext.getProcesser().transType(filter);
        }
        catch (Exception ex){
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5078, ex, ExceptionLevel.Error, false, filter.getFilterField(), filter.getValue());
        }
        //同时包含是否会有问题
        String filterValue = filter.getValue();
        //是否需要转义
        boolean needEscape = needEscape(filter,filterValue);
        if(needEscape) {
            //字符转义
            filterValue = escapeFilterValue(filterValue);
        }
        if (filter.getCompare() == ExpressCompareType.Like || filter.getCompare() == ExpressCompareType.NotLike) {
            value = "%" + filterValue + "%";
        } else if (filter.getCompare() == ExpressCompareType.LikeStartWith || filter.getCompare() == ExpressCompareType.NotLikeStartWith) {
            value = filterValue + "%";
        } else if (filter.getCompare() == ExpressCompareType.LikeEndWith || filter.getCompare() == ExpressCompareType.NotLikeEndWith) {
            value = "%" + filterValue;
        }
        if (filter.getCompare() == ExpressCompareType.LikeIgnoreCase) {
            if (value == null || value instanceof String == false)
                throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5043, false, filter.getFilterField(), value == null ? "null" : value.getClass().getTypeName());
            //sqlserver lower函数
            if (!(CAFContext.current.getDbType() == DbType.SQLServer && (dataType == GspDbDataType.Clob || dataType == GspDbDataType.NClob))) {
                value = "%" + filterValue.toLowerCase() + "%";
            } else {
                value = "%" + filterValue + "%";
            }
        }
        DbParameter paramItem = buildParam(filter.getFilterField() + paramNum.argvalue, dataType, value);
        parameters.add(paramItem);
        paramNum.argvalue++;
    }

    private boolean needEscape(FilterCondition filterCondition, String value) {
        //过滤条件启用转义
        if(filterCondition.isEnableEscape()) {
            //需要转义的字符通常为 _ 和 %，但MySql、pg必须将\也作为转义符，
            List<String> escapeCharacters = new ArrayList<>(Arrays.asList("_", "%", "\\"));

            //如果value中存在需要转义的字符，则返回true
            for (String escapeChar : escapeCharacters) {
                if (value.contains(escapeChar))
                    return true;
            }
        }
        return false;
    }

    /**
     * 根据筛选值，返回处理后的sql片段
     * @param value 为sql片段，如  like ?
     * @return
     */
    private String handleEscapeSql(String value) {
        if (value == null || value.length() ==0) {
            return value;
        }
        if(CAFContext.current.getDbType()== DbType.MySQL){
            //mysql数据库必须为 escape '\\' 形式，否则报错
            return value + " escape '\\\\'";
        }
        //采用通用的反斜杠作为转义字符串
        return value + " escape '\\'";
    }

    /**
     * 返回转义后的字符串
     *
     * @param filterValue 过滤字符串
     * @return
     */
    private String escapeFilterValue(String filterValue) {
        if (filterValue == null) {
            return null;
        }
        //需要转义的字符除通配符 _ 和 %外，需要把转义字符\加上
        List<String> escapeCharacters = new ArrayList<>(Arrays.asList("\\","_", "%"));

        for (String replacechar : escapeCharacters) {
            filterValue = filterValue.replace(replacechar, "\\" + replacechar);
        }
        return filterValue;
    }
}

