package com.inspur.edp.cef.spi.session;

import javax.annotation.Nonnull;
import java.util.HashMap;

/**
 * 反序列化上下文
 */
public class DeserializationContext {
    private HashMap<String,Object> attibutes = new HashMap<>();

    /**
     * 向反序列化上下文添加属性值
     * @param attributeName
     * @param attributeValue
     */
    public void putAttribute(@Nonnull String attributeName,@Nonnull Object attributeValue){
        this.attibutes.put(attributeName,attributeValue);
    }

    /**
     * 从反序列化上下文获取属性值
     * @param attributeName
     * @return
     */
    public Object getAttribute(@Nonnull String attributeName) {
        return this.attibutes.get(attributeName);
    }
}
