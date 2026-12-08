package com.lostslot.interfaces.websocket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final SlotWebSocketHandler slotWebSocketHandler;
    private final String allowedOrigins;

    public WebSocketConfig(
            SlotWebSocketHandler slotWebSocketHandler,
            @Value("${lostslot.websocket.allowed-origins:*}") String allowedOrigins
    ) {
        this.slotWebSocketHandler = slotWebSocketHandler;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(slotWebSocketHandler, "/ws/slot")
                .setAllowedOriginPatterns(allowedOrigins.split(","));
    }
}
