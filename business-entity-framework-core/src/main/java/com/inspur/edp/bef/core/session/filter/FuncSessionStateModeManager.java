package com.inspur.edp.bef.core.session.filter;

/**
 * @author: wangmj
 * @date: 2025/2/26
 * @Description:
 **/
public class FuncSessionStateModeManager {
    private static final FuncSessionStateModeManager instance = new FuncSessionStateModeManager();
    private boolean inProc = true;

    private FuncSessionStateModeManager() {
    }

    public static FuncSessionStateModeManager getInstance() {
        return instance;
    }

    public boolean isInProc() {
        return inProc;
    }

    public void setInProc(boolean inProc) {
        this.inProc = inProc;
    }
}
