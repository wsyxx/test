package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;

/**
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class InProcessor extends FilterConditionProcessor {
    /**
     * 获取比较符 > ?0
     * @return
     */
    protected String getCompareAndParam(String param){
        FilterCondition filter = filterContext.getFilterCondition();
        boolean userBindingParam = filter.getInValues() != null && filter.getInValues().size() > 0 ? true : false;
        if(filterContext.getFilterCondition().getCompare() == ExpressCompareType.In){
            return userBindingParam ? " IN" + param : " IN";
        }

        return userBindingParam ? " NOT IN" + param : " NOT IN";

    }

}

