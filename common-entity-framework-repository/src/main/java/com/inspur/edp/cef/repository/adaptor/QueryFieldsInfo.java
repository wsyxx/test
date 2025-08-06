package com.inspur.edp.cef.repository.adaptor;

import lombok.Data;

import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * 查询字段信息
 * 1.selectFields
 * 2.mapping映射
 * @author: wangmj
 * @date: 2024/12/31
 * @Description:
 **/
@Data
public class QueryFieldsInfo {
    private String queryFields;
    private LinkedHashMap<String, Integer> fieldsMapping = new LinkedHashMap<>();
}
