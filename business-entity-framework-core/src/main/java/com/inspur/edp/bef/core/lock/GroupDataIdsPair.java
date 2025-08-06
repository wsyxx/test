package com.inspur.edp.bef.core.lock;

import java.util.HashMap;
import java.util.HashSet;

/**
 *  class GroupDataIdsPair
 */
public class GroupDataIdsPair {

    /**
     * 被加锁的数据编号列表
     */
    private final HashSet<String> dataIds = new HashSet<>();
    /**
     * 失败的数据编号列表
     * key：dataId
     * value:锁定当前数据的用户名
     */
    private final HashMap<String, String> failedDataIds = new HashMap<>();
    /**
     * 批量锁分组编号
     */
    private String groupId;

    public final String getGroupId() {
        return groupId;
    }

    public final void setGroupId(String value) {
        groupId = value;
    }

    public final HashSet<String> getDataIds() {
        return dataIds;
    }

    public final HashMap<String, String> getFailedDataIds() {
        return failedDataIds;
    }

}