package com.inspur.edp.commonmodel.core.session.properties;

import lombok.Data;

/**
 * 会话状态
 */
@Data
public class SessionState {
    private StateMode mode = StateMode.InProc;
}
