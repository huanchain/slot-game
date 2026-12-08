package com.lostslot.interfaces.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostslot.application.command.DepositFundsCommand;
import com.lostslot.application.command.ExecuteSpinCommand;
import com.lostslot.application.command.InitSessionCommand;
import com.lostslot.application.command.UpdateBetCommand;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.RtpSpecView;
import com.lostslot.application.dto.SessionStateView;
import com.lostslot.application.dto.SpinResultView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.exception.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Primary inbound WebSocket adapter routing client commands to the DDD Application Service.
 * Enforces strict per-connection session binding, safe numeric parsing, and spin rate limiting.
 */
@Component
public class SlotWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(SlotWebSocketHandler.class);
    private static final Pattern SAFE_DECIMAL_PATTERN = Pattern.compile("^-?\\d{1,10}(\\.\\d{1,4})?$");

    private final ObjectMapper objectMapper;
    private final SlotGameApplicationService gameService;
    private final WebSocketBroadcaster broadcaster;
    private final long minSpinIntervalMs;
    private final Map<String, String> wsToGameSession = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSpinTimestampMs = new ConcurrentHashMap<>();

    public SlotWebSocketHandler(
            ObjectMapper objectMapper,
            SlotGameApplicationService gameService,
            WebSocketBroadcaster broadcaster,
            @Value("${lostslot.websocket.min-spin-interval-ms:80}") long minSpinIntervalMs
    ) {
        this.objectMapper = objectMapper;
        this.gameService = gameService;
        this.broadcaster = broadcaster;
        this.minSpinIntervalMs = Math.max(0L, minSpinIntervalMs);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broadcaster.register(session);
        log.info("WebSocket connected: {} (active={})", session.getId(), broadcaster.connectedCount());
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
                case GET_RTP -> handleGetRtp(wsId, requestId);
                case GET_STATE -> handleGetState(wsId, requestId, payload);
                case PING -> handlePing(wsId, requestId, payload);
                default -> sendError(wsId, requestId, "UNSUPPORTED_ACTION",
                        "Client cannot send message type: " + type);
            }
        } catch (JsonProcessingException ex) {
            sendError(wsId, null, "INVALID_JSON", "Malformed JSON message payload");
        } catch (SessionMismatchException ex) {
            sendError(wsId, requestId, "SESSION_MISMATCH", ex.getMessage());
        } catch (RateLimitExceededException ex) {
            sendError(wsId, requestId, "RATE_LIMITED", ex.getMessage());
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
        lastSpinTimestampMs.remove(session.getId());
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
        String gameSessionId = resolveBoundSessionId(wsId, payload);
        enforceSpinRateLimit(wsId);
        SpinResultView result = gameService.executeSpin(new ExecuteSpinCommand(gameSessionId));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SPIN_RESULT, requestId, result));
    }

    private void handleSetBet(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveBoundSessionId(wsId, payload);
        BigDecimal betAmount = decimalOrThrow(payload, "betAmount");
        SessionStateView state = gameService.updateBet(new UpdateBetCommand(gameSessionId, betAmount));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handleDeposit(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveBoundSessionId(wsId, payload);
        BigDecimal amount = decimalOrThrow(payload, "amount");
        SessionStateView state = gameService.depositFunds(new DepositFundsCommand(gameSessionId, amount));
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.SESSION_STATE, requestId, state));
    }

    private void handleGetPaytable(String wsId, String requestId) {
        PaytableView paytable = gameService.getPaytable();
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.PAYTABLE, requestId, paytable));
    }

    private void handleGetRtp(String wsId, String requestId) {
        RtpSpecView rtpSpec = gameService.getRtpSpec();
        broadcaster.sendTo(wsId, WsEnvelope.of(WsMessageType.RTP_SPEC, requestId, rtpSpec));
    }

    private void handleGetState(String wsId, String requestId, JsonNode payload) {
        String gameSessionId = resolveBoundSessionId(wsId, payload);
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

    /**
     * Prevents cross-session hijacking by enforcing that gameplay messages strictly act on the
     * session bound to this WebSocket connection during SESSION_INIT.
     */
    private String resolveBoundSessionId(String wsId, JsonNode payload) {
        String boundSessionId = wsToGameSession.get(wsId);
        if (boundSessionId == null) {
            throw new IllegalArgumentException("Session not initialized on this WebSocket connection; send SESSION_INIT first");
        }
        String requestedSessionId = textOrNull(payload, "sessionId");
        if (requestedSessionId != null && !boundSessionId.equals(requestedSessionId)) {
            throw new SessionMismatchException("Payload sessionId does not match the session bound to this connection");
        }
        return boundSessionId;
    }

    private void enforceSpinRateLimit(String wsId) {
        if (minSpinIntervalMs <= 0L) {
            return;
        }
        long now = System.currentTimeMillis();
        Long previous = lastSpinTimestampMs.get(wsId);
        if (previous != null && (now - previous) < minSpinIntervalMs) {
            throw new RateLimitExceededException("Spin requests are too frequent; please wait a moment");
        }
        lastSpinTimestampMs.put(wsId, now);
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asText();
        return value.isBlank() ? null : value.trim();
    }

    private BigDecimal decimalOrThrow(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            throw new IllegalArgumentException("Missing required numeric field: " + field);
        }
        JsonNode val = node.get(field);
        String raw = val.isNumber() ? val.decimalValue().toPlainString() : val.asText().trim();
        if (!SAFE_DECIMAL_PATTERN.matcher(raw).matches()) {
            throw new IllegalArgumentException("Invalid numeric format for field '" + field + "': " + raw);
        }
        return new BigDecimal(raw);
    }

    private void sendError(String wsId, String requestId, String code, String message) {
        broadcaster.sendTo(wsId, WsEnvelope.of(
                WsMessageType.ERROR,
                requestId,
                new WsErrorDto(code, message)
        ));
    }

    public record WsErrorDto(String code, String message) {}

    private static final class SessionMismatchException extends RuntimeException {
        private SessionMismatchException(String message) {
            super(message);
        }
    }

    private static final class RateLimitExceededException extends RuntimeException {
        private RateLimitExceededException(String message) {
            super(message);
        }
    }
}
