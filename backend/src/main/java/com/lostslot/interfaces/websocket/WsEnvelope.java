package com.lostslot.interfaces.websocket;

import java.time.Instant;

public record WsEnvelope<T>(
        WsMessageType type,
        String requestId,
        T payload,
        Instant timestamp
) {
    public static <T> WsEnvelope<T> of(WsMessageType type, String requestId, T payload) {
        return new WsEnvelope<>(type, requestId, payload, Instant.now());
    }

    public static <T> WsEnvelope<T> broadcast(WsMessageType type, T payload) {
        return new WsEnvelope<>(type, null, payload, Instant.now());
    }
}
