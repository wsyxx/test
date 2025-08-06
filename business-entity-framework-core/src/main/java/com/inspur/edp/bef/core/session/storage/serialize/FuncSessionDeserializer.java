package com.inspur.edp.bef.core.session.storage.serialize;

import com.inspur.edp.bef.core.session.FuncSession;

/**
 * @author zhangweiqing
 * @since 2025/1/8 9:15
 */
public interface FuncSessionDeserializer {
    FuncSession deserialize(String funcSessionString);
}
