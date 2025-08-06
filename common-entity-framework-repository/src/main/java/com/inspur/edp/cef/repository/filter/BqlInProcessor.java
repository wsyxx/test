package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.entity.condition.advanceconditions.BqlConditionValue;
import com.inspur.edp.cef.repository.adaptor.KeyWordsManager;
import com.inspur.edp.cef.repository.exception.CefRepositoryException;
import com.inspur.edp.cef.repository.exception.ExceptionCode;

import static com.inspur.edp.cef.repository.utils.FilterUtil.getBqlExecutor;

/**
 * In的bql条件格式为： in (bql语句)
 * @author: wangmj
 * @date: 2024/12/27
 * @Description:
 **/
public class BqlInProcessor extends InProcessor {
    /**
     * 获取比较符 IN(sql片段)
     * @return
     */
    protected String getCompareAndParam(String param){
        FilterCondition filter = filterContext.getFilterCondition();
        if (filter.getCustomConditionValue() == null || ((filter
                .getCustomConditionValue() instanceof BqlConditionValue)) == false)
            throw new CefRepositoryException(ExceptionCode.CEF_RUNTIME_5042);
        BqlConditionValue bqlConditionValue = (BqlConditionValue) filter.getCustomConditionValue();
        String bqlString = getBqlExecutor().translateBql(bqlConditionValue.getBql(), bqlConditionValue.getRefBEIds());
        if(filter.getCompare() == ExpressCompareType.In){
            return String.format(" in(%1$s) ", bqlString);
        }
        else {
            return String.format(" not in(%1$s) ", bqlString);
        }
    }

}

