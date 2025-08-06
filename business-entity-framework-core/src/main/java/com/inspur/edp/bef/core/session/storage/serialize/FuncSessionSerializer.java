package com.inspur.edp.bef.core.session.storage.serialize;

import com.inspur.edp.bef.core.session.FuncSession;

/**
 * @author zhangweiqing
 * @since 2025/1/8 9:03
 */
public interface FuncSessionSerializer {
    String serialize(FuncSession funcSession);
}
