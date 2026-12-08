package com.lostslot.interfaces.websocket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

import java.util.Arrays;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private static final int MAX_MESSAGE_BYTES = 16 * 1024;
    private static final long MAX_IDLE_TIMEOUT_MS = 300_000L;

    private final SlotWebSocketHandler slotWebSocketHandler;
    private final String allowedOrigins;

    public WebSocketConfig(
            SlotWebSocketHandler slotWebSocketHandler,
            @Value("${lostslot.websocket.allowed-origins:http://localhost:*,http://127.0.0.1:*}") String allowedOrigins
    ) {
        this.slotWebSocketHandler = slotWebSocketHandler;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        String[] patterns = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);

        registry.addHandler(slotWebSocketHandler, "/ws/slot")
                .setAllowedOriginPatterns(patterns);
    }

    @Bean
    public ServletServerContainerFactoryBean createWebSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(MAX_MESSAGE_BYTES);
        container.setMaxBinaryMessageBufferSize(MAX_MESSAGE_BYTES);
        container.setMaxSessionIdleTimeout(MAX_IDLE_TIMEOUT_MS);
        return container;
    }
}
