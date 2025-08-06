package com.inspur.edp.bef.core.session.storage;

import com.inspur.edp.bef.core.session.FuncSession;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * @author zhangweiqing
 * @since 2025/2/21 14:12
 */
public interface FuncSessionStorage {
    void saveAndUnmarkUsing(FuncSession funcSession);

    FuncSession getAndMarkUsing(String sessionId, @Nullable FuncSession funcSession);

    void remove(String sessionId);
}
