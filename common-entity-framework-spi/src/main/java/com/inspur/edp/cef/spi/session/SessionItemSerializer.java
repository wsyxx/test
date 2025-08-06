package com.inspur.edp.cef.spi.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inspur.edp.cef.api.session.ICefSessionItem;

/**
 * CefSessionItem自定义序列化接口
 */
public interface SessionItemSerializer {
    /**
     * 序列化接口
     * @param sessionItemNode 待写入的Json节点
     * @param item 待序列化的对象
     */
    void serialize(ObjectNode sessionItemNode, ICefSessionItem item);

    /**
     * 反序列化
     * @param jsonNode
     * @param deserializationContext
     * @return
     */
    ICefSessionItem deserialize(String key, JsonNode jsonNode,DeserializationContext deserializationContext);
}
