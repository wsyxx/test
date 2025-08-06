package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.FilterConditionParameter;
import com.inspur.edp.cef.entity.condition.IllegalFilterConditionArgsException;

import java.util.Arrays;
import java.util.List;

/**
 * 使用value的in条件处理器
 * 此种条件存在历史债务，产品部传入的条件格式存在sql注入的格式，比如   1'\r\n'2'\r\n3 这种通过单引号分割录入
 * 1.支持sql片段子查询
 * 2.支持\r\n分割
 *
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class InConditionWithValueProcessor extends InProcessor {

    public static String buildInCondition(String[] values, boolean isNum, String propName) {
        return buildInCondition(Arrays.asList(values), isNum, propName);
    }

    //todo \r\n 传入的条件包含sql注入的能否兼容处理。
    public static String buildInCondition(List values, boolean isNum, String propName) {
        //当values为null 或 values个数为0 时，拼接出的sql都不正确，所以此时应该直接抛错
        if (values == null || values.size() == 0) {
            throw new IllegalFilterConditionArgsException(com.inspur.edp.cef.entity.exception.ExceptionCode.CEF_RUNTIME_1026);
        }

        StringBuilder dataIdsCondition = new StringBuilder("(");

        //每批次数据个数
        int batchCount = 999;
        int groupCount = (values.size() % batchCount == 0) ? values.size() / batchCount : (values.size() / batchCount + 1);
        int stratNum = 0;
        int endNum = 0;

        for (int i = 1; i <= groupCount; i++) {
            int searchCount;
            if (i == groupCount) {
                searchCount = values.size() - (i - 1) * batchCount;
            } else {
                searchCount = batchCount;
            }

            if (i > 1) {
                dataIdsCondition.append(" OR " + propName + " IN (");
            }
            endNum = endNum + searchCount;
            for (int j = stratNum; j < endNum; j++) {
                if (j > stratNum) {
                    dataIdsCondition.append(",");
                }
                if (isNum) {
                    dataIdsCondition.append(values.get(j));
                } else {
                    dataIdsCondition.append("'");
                    dataIdsCondition.append(values.get(j));
                    dataIdsCondition.append("'");
                }
            }
            dataIdsCondition.append(")");
            stratNum = stratNum + searchCount;
        }
        return String.valueOf(dataIdsCondition);
    }

    /**
     * 获取SQL条件片段,in条件添加().
     *
     * @return
     */
    public String getSqlConditionSnippet() {
        prepare();

        StringBuilder sb = new StringBuilder();
        sb.append(filterContext.getFilterCondition().getLbracket());
        sb.append("(");
        sb.append(getColumnName());
        sb.append(getCompareAndParam(getPlaceParam()));
        sb.append(getAfterCompare());
        sb.append(")");
        sb.append(filterContext.getFilterCondition().getRbracket());
        sb.append(trans2DbRelation(filterContext.getFilterCondition().getRelation()));
        addParameter();
        return sb.toString();
    }

    /**
     * 使用value传参的in是不带参数绑定的，支持子查询
     *
     * @param param
     * @return
     */
    @Override
    protected String getCompareAndParam(String param) {
        if (filterContext.getFilterCondition().getCompare() == ExpressCompareType.In) {
            return " IN";
        }
        return " NOT IN";
    }

    @Override
    protected String getAfterCompare() {
        FilterCondition filter = filterContext.getFilterCondition();
        RefObject<Integer> paramNum = filterContext.getParamNum();
        String columnName = getColumnName();
        GspDbDataType dataType = filterContext.getDataType();
        String inCondi = buildInCondition(filter, paramNum, dataType, columnName);
        return inCondi;
    }

    /**
     * 添加的是sql片段种传递的参数
     */
    @Override
    protected void addParameter() {
        FilterCondition filter = filterContext.getFilterCondition();
        List<DbParameter> parameters = filterContext.getParameters();
        if (filter.getExtenalParameter() != null && filter.getExtenalParameter().size() > 0) {
            int Param = 0;
            for (FilterConditionParameter parameter : filter.getExtenalParameter()) {
                GspDbDataType gspDbDataType = getGspDbDataType(parameter.getGspDbDataType());
                DbParameter dbParameter = new DbParameter("param" + (Param++), gspDbDataType, parameter.getValue());
                parameters.add(dbParameter);
                //这里不用再++参数，替换占位符placeHolder的时候已经处理
//                paramNum.argvalue++;
            }
        }
    }

    private String buildInCondition(FilterCondition filter, RefObject<Integer> refNum, GspDbDataType dataType, String propName) {
        if (filter.getValue().indexOf("(") == 0 && filter.getValue().lastIndexOf(")") == filter.getValue().length() - 1) {
            return filter.getValue();
        }
        if (filter.getValue().toUpperCase().contains("SELECT")) {
            //替换占位符，此处已经对argValue进行++处理，addParameter的时候不用单独处理
            while (filter.getValue().contains("?placeHolder")) {
                filter.setValue(filter.getValue().replaceFirst("\\?placeHolder", "?" + refNum.argvalue++));
            }
            return "(" + filter.getValue() + ")";
        }
        String value = filter.getValue().trim();
        String[] values = value.split("\r\n");

        boolean isNum = dataType == GspDbDataType.SmallInt || dataType == GspDbDataType.Int || dataType == GspDbDataType.Long || dataType == GspDbDataType.Decimal;
        return buildInCondition(values, isNum, propName);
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

        }
        return GspDbDataType.VarChar;
    }

}

