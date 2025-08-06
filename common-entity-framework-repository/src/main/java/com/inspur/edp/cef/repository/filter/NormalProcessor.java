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

import java.util.List;

/**
 * 对于部分数据库可能不支持空串，会转换成is null,需要注意
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class NormalProcessor extends FilterConditionProcessor {

    /**
     * 这个地方会将 > '' 转换成is null
     */
    @Override
    public FilterConditionProcessor convert() {
        FilterCondition filter = filterContext.getFilterCondition();
        if ("".equals(filter.getValue()) &&
                (CAFContext.current.getDbType() == DbType.Oracle || CAFContext.current.getDbType() == DbType.OceanBase ||
                        CAFContext.current.getDbType() == DbType.Kingbase || CAFContext.current.getDbType() == DbType.GaussDB )) {
            if (filter.getCompare() == ExpressCompareType.IsNot || filter.getCompare() == ExpressCompareType.NotEqual) {
                filter.setCompare(ExpressCompareType.IsNot);
                filter.setValue("NUll");
            } else if (filter.getCompare() == ExpressCompareType.Is || filter.getCompare() == ExpressCompareType.Equal) {
                {
                    filter.setCompare(ExpressCompareType.Is);
                    filter.setValue("NULL");
                }
            }
        }
        IsConditionProcessor processor = null;
        if(filter.getCompare().equals(ExpressCompareType.Is) || filter.getCompare().equals(ExpressCompareType.IsNot)){
            processor = new IsConditionProcessor();
            processor.setFilterContext(this.filterContext);
        }
        return processor;
    }

    /**
     * 获取比较符 > ?0
     * @return
     */
    protected String getCompareAndParam(String param){
        switch (filterContext.getFilterCondition().getCompare()) {
            case Equal:
                return " = " + param;
            case NotEqual:
                return "<>" + param;
            case Greater:
                return ">" + param;
            case GreaterOrEqual:
                return ">=" + param;
            case Less:
                return "<" + param;
            case LessOrEqual:
                return "<=" + param;
            default:
                return "";
        }
    }

    @Override
    protected String getColumnName() {
        GspDbDataType dataType = filterContext.getDataType();

        //todo 本质就是处理了Clob,可以转移到函数的处理上
        if (CAFContext.current.getDbType() == DbType.Oracle || CAFContext.current.getDbType() == DbType.DM || CAFContext.current.getDbType() == DbType.OceanBase) {
            if (dataType == GspDbDataType.Clob || dataType == GspDbDataType.NClob) {
                return String.format("to_char(substr(%1$s,0,4000)) ", super.getColumnName());
            }
        }
        if (CAFContext.current.getDbType() == DbType.SQLServer) {
            if (dataType == GspDbDataType.Clob || dataType == GspDbDataType.NClob) {
                return String.format("convert(nvarchar(max),%1$s) ", super.getColumnName());
            }
        }
        return super.getColumnName();
    }

    @Override
    protected void addParameter(){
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
        DbParameter paramItem = buildParam(filter.getFilterField() + paramNum.argvalue, dataType, value);
        parameters.add(paramItem);
        paramNum.argvalue++;
    }
}

