package com.inspur.edp.bef.spi.event.saveactionevent;

import com.inspur.edp.bef.api.event.save.AfterSaveEventArgs;
import io.iec.edp.caf.commons.event.IEventListener;

/**
 * @author: wangmj
 * @date: 2025/5/15
 * @Description:
 **/
public interface IBefAfterSaveEventListener extends IEventListener {
    void afterSave(AfterSaveEventArgs paramAfterSaveEventArgs);
}
