package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.advanceconditions.BqlConditionValue;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;

import static com.inspur.edp.cef.repository.utils.FilterUtil.getBqlExecutor;

/**
 * In的bql条件格式为： field in (bql语句)
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class IsConditionProcessor extends FilterConditionProcessor {

    @Override
    protected String getCompareAndParam(String param) {
        switch (filterContext.getFilterCondition().getCompare()) {
            case Is:
                return " IS NULL";
            case IsNot:
                return " IS NOT NULL";
            default:
                return "";
        }
    }
}

