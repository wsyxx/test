package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.DbParameter;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.advanceconditions.BqlConditionValue;
import com.inspur.edp.cef.repository.adaptor.KeyWordsManager;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.dataaccess.DbType;

import java.util.List;

import static com.inspur.edp.cef.repository.utils.FilterUtil.getBqlExecutor;

/**
 * 使用inValue的in条件处理器
 * in条件处理器只负责将输入的条件组装成in条件片段，对于大批量报错的问题，需要由外层进行判断选择合适的处理策略
 * 比如分组查询等。
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class InConditionWithInValueProcessor extends InProcessor {
    /**
     * 获取in的SQL条件片段
     * 1. (field in(?0)) and=
     * 2. (field in
     * @return
     */
    public String getSqlConditionSnippet(){
        prepare();

        FilterCondition filterCondition = filterContext.getFilterCondition();
        List<DbParameter> parameters = filterContext.getParameters();
        RefObject<Integer> paramNum = filterContext.getParamNum();
        String columnName = getColumnName();
        GspDbDataType dataType = filterContext.getDataType();
        int inSize = filterCondition.getInValues().size();
        int batchCount = 999;
        //调大每批个数，避免Hibernate替换in条件时触发堆栈溢出（9710和11988之间报错）
        if(inSize > 9000 && !(CAFContext.current.getDbType() == DbType.Oracle)){
            batchCount = 3000;
        }
        //如果是SQLServer超过2000，就直接拼接字符串
        if (CAFContext.current.getDbType() == DbType.SQLServer) {
            if (inSize > 2000 && (dataType == GspDbDataType.VarChar || dataType == GspDbDataType.NVarChar)) {
                StringBuilder inValue = new StringBuilder();
                inValue.append("(");
                for (Object id : filterCondition.getInValues()) {
                    inValue.append("'");
                    inValue.append(id.toString());
                    inValue.append("',");
                }
                //todo 是不是效率不行？
                String strValue = inValue.substring(0, inValue.length() - 1);
                strValue += ")";
                return String.format(" %1$s " + columnName + " %2$s %3$s%4$s %5$s ",
                        filterCondition.getLbracket(), filterCondition.getCompare(), strValue, filterCondition.getRbracket(), trans2DbRelation(filterCondition.getRelation()));
            }
        }
        if (inSize <= batchCount) {
            String inValueFormat = getCompareAndParam(getPlaceParam());
            DbParameter paramItem = buildParam(filterCondition.getFilterField() + paramNum.argvalue, dataType, filterCondition.getInValues());
            parameters.add(paramItem);
            filterContext.getParamNum().argvalue++;
            return String.format(" %1$s " + columnName + " %2$s%3$s  %4$s  ",
                    filterCondition.getLbracket(), inValueFormat, filterCondition.getRbracket(), trans2DbRelation(filterCondition.getRelation()));
        }

        StringBuilder sbInFormat = new StringBuilder();
        int batchSize = inSize % batchCount == 0 ? inSize / batchCount : (inSize / batchCount + 1);
        String operator = filterCondition.getCompare() == ExpressCompareType.In ? "in" : " not in";
        sbInFormat.append(" (");
        for (int i = 0; i < batchSize; i++) {
            if (i == 0) {
                sbInFormat.append(String.format("%s %s (", columnName, operator));
            } else {
                sbInFormat.append(String.format(" or %s %s(", columnName, operator));
            }
            sbInFormat.append(String.format("?%s ", paramNum.argvalue));
            sbInFormat.append(") ");

            int fromIndex = i * batchCount;
            int toIndex = (i + 1) * batchCount;
            toIndex = toIndex > filterCondition.getInValues().size() ? filterCondition.getInValues().size() : toIndex;
            if (inSize > 15000 && (dataType == GspDbDataType.VarChar || dataType == GspDbDataType.NVarChar || dataType == GspDbDataType.Char || dataType == GspDbDataType.NChar || dataType == GspDbDataType.Clob || dataType == GspDbDataType.NClob)) {
                StringBuilder sbTemp = new StringBuilder();
                List tempList = filterCondition.getInValues().subList(fromIndex, toIndex);
                for (int i1 = 0; i1 < tempList.size(); i1++) {
                    if (i1 == 0) {
                        sbTemp.append(String.format("'%1$s'", tempList.get(i1)));
                    } else {
                        sbTemp.append(String.format(",'%1$s'", tempList.get(i1)));
                    }
                }
                DbParameter paramItem = buildParam(filterCondition.getFilterField() + paramNum.argvalue, dataType, sbTemp.toString());
                parameters.add(paramItem);
                paramNum.argvalue++;
            } else {
                DbParameter paramItem = buildParam(filterCondition.getFilterField() + paramNum.argvalue, dataType, filterCondition.getInValues().subList(fromIndex, toIndex));
                parameters.add(paramItem);
                paramNum.argvalue++;
            }
        }
        sbInFormat.append(") ");
        return String.format(" %1$s %2$s%3$s  %4$s  ",
                filterCondition.getLbracket(), sbInFormat.toString(), filterCondition.getRbracket(), trans2DbRelation(filterCondition.getRelation()));
    }

    protected String getCompareAndParam(String param){
        if(filterContext.getFilterCondition().getCompare() == ExpressCompareType.In){
            return " IN" + param ;
        }
        return  " NOT IN" + param;

    }

}

