package com.inspur.edp.bef.spi.lcp;

import com.inspur.edp.bef.api.lcp.IStandardLcp;

/**
 * 基于条件的StandardLcp创建后事件扩展
 */
public interface StandardLcpCreatedListener {

    /**
     * 是否处理事件
     * * @param configId
     * @return
     */
    boolean shouldHandle(String configId);


    /**
     * 当LCP创建后调用
     * @param standardLcp 创建的对象实例
     */
    void afterStandardLcpCreated(IStandardLcp standardLcp);
}
