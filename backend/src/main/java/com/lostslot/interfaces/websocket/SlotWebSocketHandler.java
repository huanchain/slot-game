package com.lostslot.interfaces.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostslot.application.command.DepositFundsCommand;
import com.lostslot.application.command.ExecuteSpinCommand;
import com.lostslot.application.command.InitSessionCommand;
import com.lostslot.application.command.UpdateBetCommand;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.SessionStateView;
import com.lostslot.application.dto.SpinResultView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.exception.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Primary inbound WebSocket adapter routing client commands to the DDD Application Service.
 */
@Component
public class SlotWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(SlotWebSocketHandler.class);

    private final ObjectMapper objectMapper;
    private final SlotGameApplicationService gameService;
    private final WebSocketBroadcaster broadcaster;
    private final Map<String, String> wsToGameSession = new ConcurrentHashMap<>();

    public SlotWebSocketHandler(
            ObjectMapper objectMapper,
            SlotGameApplicationService gameService,
            WebSocketBroadcaster broadcaster
    ) {
        this.objectMapper = objectMapper;
        this.gameService = gameService;
        this.broadcaster = broadcaster;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broadcaster.register(session);
        log.info("WebSocket connected: {} (active={})", session.getId(), broadcaster.connectedCount());
        // Push latest progressive jackpots immediately upon connect
        broadcaster.sendTo(session.getId(),
                WsEnvelope.broadcast(WsMessageType.JACKPOT_UPDATE, gameService.getJackpots()));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String wsId = session.getId();
        String requestId = null;

        try {
            JsonNode root = objectMapper.readTree(message.getPayload());
            if (root == null || !root.hasNonNull("type")) {
                sendError(wsId, null, "INVALID_MESSAGE", "Message must include a 'type' field");
                return;
            }

            requestId = root.hasNonNull("requestId") ? root.get("requestId").asText() : null;
            WsMessageType type;
            try {
                type = WsMessageType.valueOf(root.get("type").asText().trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                sendError(wsId, requestId, "UNKNOWN_MESSAGE_TYPE",
                        "Unsupported message type: " + root.get("type").asText());
                return;
            }

            JsonNode payload = root.path("payload");
            switch (type) {
                case SESSION_INIT -> handleSessionInit(wsId, requestId, payload);
                case SPIN -> handleSpin(wsId, requestId, payload);
                case SET_BET -> handleSetBet(wsId, requestId, payload);
                case DEPOSIT -> handleDeposit(wsId, requestId, payload);
                case GET_PAYTABLE -> handleGetPaytable(wsId, requestId);
                case GET_STATE -> handleGetState(wsId, requestId, payload);
                case PING -> handlePing(wsId, requestId, payload);
                default -> sendError(wsId, requestId, "UNSUPPORTED_ACTION",
                        "Client cannot send message type: " + type);
            }
        } catch (DomainException ex) {
            sendError(wsId, requestId, ex.getErrorCode(), ex.getMessage());
        } catch (IllegalArgumentException ex) {
            sendError(wsId, requestId, "INVALID_ARGUMENT", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unhandled error processing WS message for {}", wsId, ex);
            sendError(wsId, requestId, "INTERNAL_ERROR", "An unexpected server error occurred");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broadcaster.unregister(session.getId());
        wsToGameSession.remove(session.getId());
        log.info("WebSocket closed: {} status={} (active={})",
                session.getId(), status, broadcaster.connectedCount());
    }

    private void handleSessionInit(String wsId, String requestId, JsonNode payload) {
        String existingSessionId = textOrNull(payload, "sessionId");
        if (existingSessionId == null) {
            existingSessionId = textOrNull(payload, "existingSessionId");
        }
        String playerName = textOrNull(payload, "playerName");

        SessionStateView state = gameService.initOrResumeSession(
                new InitSessionCommand(existingSessionId, playerName));
        wsToGameSession.put(wsId, state.sessionId());

        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handleSpin(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveGameSessionId(wsId, payload);
        SpinResultView result = gameService.executeSpin(new ExecuteSpinCommand(gameSessionId));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SPIN_RESULT, requestId, result));
    }

    private void handleSetBet(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveGameSessionId(wsId, payload);
        BigDecimal betAmount = decimalOrThrow(payload, "betAmount");
        SessionStateView state = gameService.updateBet(new UpdateBetCommand(gameSessionId, betAmount));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handleDeposit(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveGameSessionId(wsId, payload);
        BigDecimal amount = decimalOrThrow(payload, "amount");
        SessionStateView state = gameService.depositFunds(new DepositFundsCommand(gameSessionId, amount));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handleGetPaytable(String wsId, String requestId) {
        PaytableView paytable = gameService.getPaytable();
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.PAYTABLE, requestId, paytable));
    }

    private void handleGetState(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveGameSessionId(wsId, payload);
        SessionStateView state = gameService.getSessionState(gameSessionId);
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handlePing(String wsId, String requestId, JsonNode payload) {
        long clientTime = payload.hasNonNull("clientTime") ? payload.get("clientTime").asLong() : 0L;
        broadcaster.sendTo(wsId, WsEnvelope.of(
                WsMessageType.PONG,
                requestId,
                Map.of("clientTime", clientTime, "serverTime", Instant.now().toEpochMilli())
        ));
    }

    private String resolveGameSessionId(String wsId, JsonNode payload) {
        String fromPayload = textOrNull(payload, "sessionId");
        if (fromPayload != null) {
            wsToGameSession.put(wsId, fromPayload);
            return fromPayload;
        }
        return wsToGameSession.get(wsId);
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asText();
        return value.isBlank() ? null : value;
    }

    private BigDecimal decimalOrThrow(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            throw new IllegalArgumentException("Missing required numeric field: " + field);
        }
        JsonNode val = node.get(field);
        if (val.isNumber()) {
            return val.decimalValue();
        }
        return new BigDecimal(val.asText());
    }

    private void sendError(String wsId, String requestId, String code, String message) {
        broadcaster.sendTo(wsId, WsEnvelope.of(
                WsMessageType.ERROR,
                requestId,
                new WsErrorDto(code, message)
        ));
    }

    public record WsErrorDto(String code, String message) {
    }
}
