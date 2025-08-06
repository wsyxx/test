package com.inspur.edp.bef.api.context;

import com.inspur.edp.bef.api.lcp.BefContext;

/**
 * Bef业务上下文接口，便于befContext中使用时与BefBizContext解耦
 */
public interface IBefBizContext {
    /**
     * 获取BefContext上下文
     */
    BefContext getBefContext();

    /**
     * 设置BefContext上下文
     * @param context
     */
    void setBefContext(BefContext context);

    /**
     * 是否包含指定key的变量
     * @param key
     * @return
     */
    Boolean containsSessionItem(String key);
    /**
     * 返回跨请求的上下文变量
     * @param key
     * @return
     */
    String getSessionItem(String key);

    /**
     * 设置跨请求的上下文变量
     * @param key
     * @param value
     */
    void setSessionItem(String key, String value);
}
