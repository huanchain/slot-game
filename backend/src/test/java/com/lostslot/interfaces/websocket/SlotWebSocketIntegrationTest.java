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
    void fullGameplayFlowAndSecurityGuardsWorkOverRealWebSocketConnection() throws Exception {
        BlockingQueue<JsonNode> incoming = new LinkedBlockingQueue<>();
        BlockingQueue<JsonNode> attackerIncoming = new LinkedBlockingQueue<>();

        StandardWebSocketClient client = new StandardWebSocketClient();
        WebSocketSession wsSession = connect(client, incoming);
        WebSocketSession attackerWs = connect(client, attackerIncoming);

        try {
            // 1. Initial JACKPOT_UPDATE pushed on connect
            JsonNode initialJackpot = waitForType(incoming, "JACKPOT_UPDATE");
            assertThat(initialJackpot.path("payload").path("grand").decimalValue())
                    .isGreaterThanOrEqualTo(new BigDecimal("10000.00"));
            waitForType(attackerIncoming, "JACKPOT_UPDATE");

            // 2. SPIN before SESSION_INIT must be cleanly rejected
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SPIN","requestId":"req-uninit","payload":{}}
                    """));
            JsonNode uninitErr = waitForType(incoming, "ERROR");
            assertThat(uninitErr.path("payload").path("code").asText()).isEqualTo("INVALID_ARGUMENT");

            // 3. Initialize victim session
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SESSION_INIT","requestId":"req-1","payload":{"playerName":"Indiana"}}
                    """));
            JsonNode sessionState = waitForType(incoming, "SESSION_STATE");
            assertThat(sessionState.path("requestId").asText()).isEqualTo("req-1");
            String victimSessionId = sessionState.path("payload").path("sessionId").asText();
            assertThat(victimSessionId).isNotBlank();
            assertThat(sessionState.path("payload").path("balance").decimalValue())
                    .isEqualByComparingTo("1000.00");

            // 4. Cross-session hijacking attempt from second WS client must be blocked (SESSION_MISMATCH)
            attackerWs.sendMessage(new TextMessage("""
                    {"type":"SESSION_INIT","requestId":"att-1","payload":{"playerName":"Attacker"}}
                    """));
            waitForType(attackerIncoming, "SESSION_STATE");

            attackerWs.sendMessage(new TextMessage(
                    "{\"type\":\"SPIN\",\"requestId\":\"att-hijack\",\"payload\":{\"sessionId\":\"" + victimSessionId + "\"}}"
            ));
            JsonNode mismatchErr = waitForType(attackerIncoming, "ERROR");
            assertThat(mismatchErr.path("payload").path("code").asText()).isEqualTo("SESSION_MISMATCH");

            // 5. Change bet to 10.00
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SET_BET","requestId":"req-2","payload":{"betAmount":10.00}}
                    """));
            JsonNode betUpdated = waitForType(incoming, "SESSION_STATE");
            assertThat(betUpdated.path("payload").path("currentBet").decimalValue())
                    .isEqualByComparingTo("10.00");

            // 6. Execute Spin
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SPIN","requestId":"req-3","payload":{}}
                    """));
            JsonNode spinResult = waitForType(incoming, "SPIN_RESULT");
            assertThat(spinResult.path("requestId").asText()).isEqualTo("req-3");
            assertThat(spinResult.path("payload").path("grid")).hasSize(5);
            assertThat(spinResult.path("payload").path("session").path("totalSpins").asLong()).isEqualTo(1L);

            // 7. Immediate back-to-back spin triggers RATE_LIMITED guard
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SPIN","requestId":"req-flood","payload":{}}
                    """));
            JsonNode rateErr = waitForType(incoming, "ERROR");
            assertThat(rateErr.path("payload").path("code").asText()).isEqualTo("RATE_LIMITED");

            // 8. Fetch Paytable and RTP Spec over WebSocket
            wsSession.sendMessage(new TextMessage("""
                    {"type":"GET_PAYTABLE","requestId":"req-4","payload":{}}
                    """));
            JsonNode paytable = waitForType(incoming, "PAYTABLE");
            assertThat(paytable.path("payload").path("symbols")).hasSize(10);
            assertThat(paytable.path("payload").path("paylines")).hasSize(20);

            wsSession.sendMessage(new TextMessage("""
                    {"type":"GET_RTP","requestId":"req-4b","payload":{}}
                    """));
            JsonNode rtpSpec = waitForType(incoming, "RTP_SPEC");
            assertThat(rtpSpec.path("requestId").asText()).isEqualTo("req-4b");
            assertThat(rtpSpec.path("payload").path("certifiedTotalRtpPercent").asDouble()).isEqualTo(97.19);
            assertThat(rtpSpec.path("payload").path("reelStripLengths")).hasSize(5);

            // 9. Deposit funds + reject scientific-notation DoS payload
            wsSession.sendMessage(new TextMessage("""
                    {"type":"DEPOSIT","requestId":"req-5","payload":{"amount":500.00}}
                    """));
            JsonNode afterDeposit = waitForType(incoming, "SESSION_STATE");
            assertThat(afterDeposit.path("requestId").asText()).isEqualTo("req-5");

            wsSession.sendMessage(new TextMessage("""
                    {"type":"DEPOSIT","requestId":"req-dos","payload":{"amount":"1e9999999"}}
                    """));
            JsonNode dosErr = waitForType(incoming, "ERROR");
            assertThat(dosErr.path("payload").path("code").asText()).isEqualTo("INVALID_ARGUMENT");

            // 10. Invalid bet triggers clean ERROR envelope
            wsSession.sendMessage(new TextMessage("""
                    {"type":"SET_BET","requestId":"req-6","payload":{"betAmount":999.00}}
                    """));
            JsonNode errorMsg = waitForType(incoming, "ERROR");
            assertThat(errorMsg.path("payload").path("code").asText()).isEqualTo("INVALID_BET");

            // 11. Heartbeat PING -> PONG
            wsSession.sendMessage(new TextMessage("""
                    {"type":"PING","requestId":"req-7","payload":{"clientTime":123456}}
                    """));
            JsonNode pong = waitForType(incoming, "PONG");
            assertThat(pong.path("payload").path("clientTime").asLong()).isEqualTo(123456L);
        } finally {
            wsSession.close();
            attackerWs.close();
        }
    }

    private WebSocketSession connect(StandardWebSocketClient client, BlockingQueue<JsonNode> sink) throws Exception {
        return client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
                sink.offer(objectMapper.readTree(message.getPayload()));
            }
        }, "ws://localhost:" + port + "/ws/slot").get(5, TimeUnit.SECONDS);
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
