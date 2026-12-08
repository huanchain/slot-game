package com.lostslot.interfaces.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry and broadcaster for all active Lost Slot WebSocket connections.
 */
@Component
public class WebSocketBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(WebSocketBroadcaster.class);
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_SIZE_LIMIT_BYTES = 512 * 1024;

    private final ObjectMapper objectMapper;
    private final Map<String, WebSocketSession> activeSessions = new ConcurrentHashMap<>();

    public WebSocketBroadcaster(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public WebSocketSession register(WebSocketSession rawSession) {
        WebSocketSession safeSession = new ConcurrentWebSocketSessionDecorator(
                rawSession, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT_BYTES);
        activeSessions.put(rawSession.getId(), safeSession);
        return safeSession;
    }

    public void unregister(String wsSessionId) {
        activeSessions.remove(wsSessionId);
    }

    public int connectedCount() {
        return activeSessions.size();
    }

    public void sendTo(String wsSessionId, WsEnvelope<?> envelope) {
        WebSocketSession session = activeSessions.get(wsSessionId);
        if (session == null || !session.isOpen()) {
            return;
        }
        sendSafe(session, envelope);
    }

    public void broadcast(WsEnvelope<?> envelope) {
        if (activeSessions.isEmpty()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(envelope);
            TextMessage message = new TextMessage(json);
            for (WebSocketSession session : activeSessions.values()) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(message);
                    } catch (IOException | IllegalStateException e) {
                        log.debug("Failed sending broadcast to ws {}: {}", session.getId(), e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            log.error("Failed serializing broadcast envelope {}", envelope.type(), e);
        }
    }

    private void sendSafe(WebSocketSession session, WsEnvelope<?> envelope) {
        try {
            String json = objectMapper.writeValueAsString(envelope);
            session.sendMessage(new TextMessage(json));
        } catch (IOException | IllegalStateException e) {
            log.debug("Failed sending message {} to ws {}: {}", envelope.type(), session.getId(), e.getMessage());
        }
    }
}
