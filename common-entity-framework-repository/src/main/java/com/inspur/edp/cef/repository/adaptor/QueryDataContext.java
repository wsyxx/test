package com.inspur.edp.cef.repository.adaptor;

import com.inspur.edp.cef.entity.condition.EntityFilter;
import lombok.Data;

/**
 * @author: wangmj
 * @date: 2025/6/11
 * @Description:查询数据的上下文，用来组织数据
 **/
@Data
public class QueryDataContext {
    /**
     * 查询的时候传递
     */
    private EntityFilter entityFilter = new EntityFilter();

    /**
     * 检索传递的参数
     */
    private AdaptorRetrieveParam adaptorRetrieveParam;

    private String actionCode = "Query";
}
