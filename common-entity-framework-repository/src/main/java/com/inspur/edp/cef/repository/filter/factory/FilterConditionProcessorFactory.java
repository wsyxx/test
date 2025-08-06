package com.inspur.edp.cef.repository.filter.factory;

import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressValueType;
import com.inspur.edp.cef.repository.filter.*;

/**
 * @author: wangmj
 * @date: 2024/12/28
 * @Description:
 **/
public class FilterConditionProcessorFactory {
    public static FilterConditionProcessor getProcessor(FilterContext filterContext){
        FilterConditionProcessor processor = null;
        if(filterContext.getDataType() == GspDbDataType.Geometry){
            switch (filterContext.getFilterCondition().getCompare()) {
                case Is:
                case IsNot:
                    processor = new IsConditionProcessor();
                    break;
                case SpatialFunc:
                default:
                    processor = new GeometryConditionProcessor();
                    break;
            }
        }else {
            switch (filterContext.getFilterCondition().getCompare()) {
                case In:
                case NotIn: {
                    if (filterContext.getFilterCondition().getExpresstype() == ExpressValueType.Bql) {
                        processor = new BqlInProcessor();
                        break;
                    }
                    if (filterContext.getFilterCondition().getInValues() != null && filterContext.getFilterCondition().getInValues().size() > 0) {
                        processor = new InConditionWithInValueProcessor();
                    } else {
                        processor = new InConditionWithValueProcessor();
                    }
                    break;
                }
                case Is:
                case IsNot:
                    processor = new IsConditionProcessor();
                    break;
                case Like:
                case LikeStartWith:
                case LikeEndWith:
                case LikeIgnoreCase:
                case NotLike:
                case NotLikeStartWith:
                case NotLikeEndWith:
                    processor = new LikeProcessor();
                    break;
                case SpatialFunc:
                    processor = new GeometryConditionProcessor();
                    break;
                default:
                    processor = new NormalProcessor();
                    break;
            }
        }
        processor.setFilterContext(filterContext);
        FilterConditionProcessor convertProcessor = processor.convert();
        if(convertProcessor == null){
            return processor;
        }
        else {
            return convertProcessor;
        }
    }
}
