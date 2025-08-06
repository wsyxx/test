package com.inspur.edp.cef.repository.adaptor;

import lombok.Data;

/**
 * 用于组装表名的拼接
 * @author: wangmj
 * @date: 2024/12/25
 * @Description:
 **/
@Data
public class TableNameInfo {

    /**
     * 当前表表名+别名
     */
    private String mainTableName = "";

    /**
     * 关联表
     */
    private String joinTableName = "";

    /**
     * 权限SQL
     */
    private String authSql = "";

    /**
     * 需要优化，不要拼接
     * @return
     */
    public String getFullTableName(){
        return mainTableName + " " + joinTableName + " " + authSql;
    }
}
