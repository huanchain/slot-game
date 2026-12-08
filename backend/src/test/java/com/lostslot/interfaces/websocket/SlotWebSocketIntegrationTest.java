package com.lostslot.interfaces.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.math.BigDecimal;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SlotWebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullGameplayFlowWorksOverRealWebSocketConnection() throws Exception {
        BlockingQueue<JsonNode> incoming = new LinkedBlockingQueue<>();

        StandardWebSocketClient client = new StandardWebSocketClient();
        WebSocketSession wsSession = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
                incoming.offer(objectMapper.readTree(message.getPayload()));
            }
        }, "ws://localhost:" + port + "/ws/slot").get(5, TimeUnit.SECONDS);

        try {
            // 1. Initial JACKPOT_UPDATE pushed on connect
            JsonNode initialJackpot = waitForType(incoming, "JACKPOT_UPDATE");
            assertThat(initialJackpot.path("payload").path("grand").decimalValue())
                    .isGreaterThanOrEqualTo(new BigDecimal("10000.00"));

            // 2. Initialize session
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SESSION_INIT","requestId":"req-1","payload":{"playerName":"Indiana"}}
                    """));
            JsonNode sessionState = waitForType(incoming, "SESSION_STATE");
            assertThat(sessionState.path("requestId").asText()).isEqualTo("req-1");
            String sessionId = sessionState.path("payload").path("sessionId").asText();
            assertThat(sessionId).isNotBlank();
            assertThat(sessionState.path("payload").path("balance").decimalValue())
                    .isEqualByComparingTo("1000.00");

            // 3. Change bet to 10.00
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SET_BET","requestId":"req-2","payload":{"betAmount":10.00}}
                    """));
            JsonNode betUpdated = waitForType(incoming, "SESSION_STATE");
            assertThat(betUpdated.path("payload").path("currentBet").decimalValue())
                    .isEqualByComparingTo("10.00");

            // 4. Execute Spin
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SPIN","requestId":"req-3","payload":{}}
                    """));
            JsonNode spinResult = waitForType(incoming, "SPIN_RESULT");
            assertThat(spinResult.path("requestId").asText()).isEqualTo("req-3");
            assertThat(spinResult.path("payload").path("grid")).hasSize(5);
            assertThat(spinResult.path("payload").path("session").path("totalSpins").asLong()).isEqualTo(1L);

            // 5. Fetch Paytable
            wsSession.sendMessage(new TextMessage("""
                    {"type":"GET_PAYTABLE","requestId":"req-4","payload":{}}
                    """));
            JsonNode paytable = waitForType(incoming, "PAYTABLE");
            assertThat(paytable.path("payload").path("symbols")).hasSize(10);
            assertThat(paytable.path("payload").path("paylines")).hasSize(20);

            // 6. Deposit funds
            wsSession.sendMessage(new TextMessage("""
                    {"type":"DEPOSIT","requestId":"req-5","payload":{"amount":500.00}}
                    """));
            JsonNode afterDeposit = waitForType(incoming, "SESSION_STATE");
            assertThat(afterDeposit.path("requestId").asText()).isEqualTo("req-5");

            // 7. Invalid bet triggers clean ERROR envelope
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SET_BET","requestId":"req-6","payload":{"betAmount":999.00}}
                    """));
            JsonNode errorMsg = waitForType(incoming, "ERROR");
            assertThat(errorMsg.path("payload").path("code").asText()).isEqualTo("INVALID_BET");

            // 8. Heartbeat PING -> PONG
            wsSession.sendMessage(new TextMessage("""
                    {"type":"PING","requestId":"req-7","payload":{"clientTime":123456}}
                    """));
            JsonNode pong = waitForType(incoming, "PONG");
            assertThat(pong.path("payload").path("clientTime").asLong()).isEqualTo(123456L);
        } finally {
            wsSession.close();
        }
    }

    private JsonNode waitForType(BlockingQueue<JsonNode> queue, String expectedType) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            JsonNode msg = queue.poll(500, TimeUnit.MILLISECONDS);
            if (msg != null && expectedType.equals(msg.path("type").asText())) {
                return msg;
            }
        }
        throw new AssertionError("Timed out waiting for WS message type: " + expectedType);
    }
}
