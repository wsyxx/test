package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressRelationType;
import com.inspur.edp.cef.entity.condition.ExpressValueType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.repository.adaptor.KeyWordsManager;
import com.inspur.edp.cef.repository.utils.ExpressionUtil;

import java.util.List;

/**
 * 过滤条件基处理器
 * 针对条件进行处理，期望支持：
 * 1.where fieldname = '123'
 * 2.where field1=field2
 * 3.where funcName(filed1) = func('xxx')
 * 4.允许用户进行扩展
 *
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class FilterConditionProcessor {
    protected FilterContext filterContext;

    /**
     * 获取SQL条件片段
     *
     * @return
     */
    public String getSqlConditionSnippet() {
        prepare();

        StringBuilder sb = new StringBuilder();
        sb.append(filterContext.getFilterCondition().getLbracket());
        sb.append(getColumnName());
        sb.append(getCompareAndParam(getPlaceParam()));
        sb.append(getAfterCompare());
        sb.append(filterContext.getFilterCondition().getRbracket());
        sb.append(trans2DbRelation(filterContext.getFilterCondition().getRelation()));
        addParameter();
        return sb.toString();
    }

    public static String parseExpression(String expression) {
        //TODO 表达式解析集成
        return ExpressionUtil.getExpressionValue(expression) + "";
    }

    public FilterContext getFilterContext() {
        return filterContext;
    }

    public void setFilterContext(FilterContext filterContext) {
        this.filterContext = filterContext;
    }

    /**
     * 对过滤条件进行转换
     * 目前是支持=''的转换成is null/is not null
     */
    public FilterConditionProcessor convert() {
        return null;
    }

    /**
     * 获取占位符参数
     *
     * @return
     */
    protected String getPlaceParam() {
        boolean useNumberBinding = filterContext.isUseNumberBinding();
        String param = useNumberBinding ? " ?" + (getParamNum()) + " " : " ? ";
        return param;
    }

    /**
     * 获取比较符 > ?0
     *
     * @return
     */
    protected String getCompareAndParam(String param) {
        return "";
    }

    /**
     * 获取占位符后面的串,比如in不通过占位符，组装的是sql串或者实际值
     *
     * @return
     */
    protected String getAfterCompare() {
        return "";
    }

    /**
     * 获取字段名
     *
     * @return
     */
    protected String getColumnName() {
        return KeyWordsManager.getColumnAlias(filterContext.getDbColumnName());
    }

    /**
     * 获取占位符对应数字序号
     *
     * @return
     */
    protected String getParamNum() {
        return String.valueOf(filterContext.getParamNum().argvalue);
    }

    /**
     * 预处理表达式条件值
     */
    protected void prepare() {
        FilterCondition filter = filterContext.getFilterCondition();
        if (filter.getExpresstype() == ExpressValueType.Expression && !filter.isParsed()) {
            filter.setValue(parseExpression(filter.getValue()));
            filter.setParsed(true);
        }
    }

    protected DbParameter buildParam(String paramName, GspDbDataType dataType, Object paramValue) {
        paramName = KeyWordsManager.getColumnAlias(paramName);
        switch (dataType) {
            case SmallInt:
            case Int:
            case Long:
            case Decimal:
            case DateTime:
            case Date:
            case Boolean:
            case Jsonb:
            case Geometry:
                return new DbParameter(paramName, dataType, paramValue);
            case Clob:
            case NClob:
            case Char:
            case NChar:
            case VarChar:
            case NVarChar:
                if (paramValue == null)
                    return new DbParameter(paramName, dataType, paramValue);
                if (paramValue instanceof List) {
                    return new DbParameter(paramName, dataType, paramValue);
                }
                return new DbParameter(paramName, dataType, paramValue.toString());
            case Blob:
                byte[] byteAry = (byte[]) ((paramValue instanceof byte[]) ? paramValue : null);
                int length = 0;
                if (byteAry != null) {
                    length = byteAry.length;
                }
                Object value = byteAry;
                if (value == null) {
                    value = null;
                }
                return new DbParameter(paramName, dataType, value);
            default:
                throw new UnsupportedOperationException("dataType:" + dataType);
        }
    }

    /**
     * 添加绑定参数
     */
    protected void addParameter() {
    }

    protected String trans2DbRelation(ExpressRelationType relation) {
        switch (relation) {
            case And:
                return " AND ";
            case Or:
                return " OR ";
            case Empty:
                return "";
        }
        return "";
    }
}

