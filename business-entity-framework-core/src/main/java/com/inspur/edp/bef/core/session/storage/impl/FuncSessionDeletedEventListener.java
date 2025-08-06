package com.inspur.edp.bef.core.session.storage.impl;

import com.inspur.edp.bef.core.session.FuncSession;
import com.inspur.edp.bef.core.session.FuncSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;

import java.nio.charset.StandardCharsets;

/**
 * 监听FuncSession删除事件，清理内存中的FuncSession
 *
 * @author zhangweiqing
 * @since 2025/2/21 18:55
 */
@Slf4j
public class FuncSessionDeletedEventListener implements MessageListener {
    @Override
    public void onMessage(Message message, byte[] pattern) {
        byte[] body = message.getBody();
        String sessionId = new String(body, StandardCharsets.UTF_8);

        //只移除内存中的FuncSession
        FuncSessionManager funcSessionManager = FuncSessionManager.getCurrent();
        FuncSession funcSession = funcSessionManager.closeSessionWithDestroy(sessionId, false);

        log.debug("清理内存FuncSession成功, funcSessionId:{}, isLocal:{}", sessionId, funcSession != null);
    }
}
