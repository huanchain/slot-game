package com.lostslot.interfaces.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.dto.RtpSpecView;
import com.lostslot.application.dto.SessionStateView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.exception.InvalidDepositException;
import com.lostslot.domain.service.ReelStripConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SlotWebSocketHandlerTest {

    private SlotGameApplicationService gameService;
    private WebSocketBroadcaster broadcaster;
    private SlotWebSocketHandler handler;
    private WebSocketSession wsSession;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        gameService = mock(SlotGameApplicationService.class);
        broadcaster = mock(WebSocketBroadcaster.class);
        handler = new SlotWebSocketHandler(mapper, gameService, broadcaster, 80L);

        wsSession = mock(WebSocketSession.class);
        when(wsSession.getId()).thenReturn("ws-test-1");
    }

    @Test
    void returnsInvalidJsonErrorForMalformedPayload() throws Exception {
        handler.handleTextMessage(wsSession, new TextMessage("{not valid json"));

        WsEnvelope<?> env = captureSentEnvelope();
        assertThat(env.type()).isEqualTo(WsMessageType.ERROR);
        SlotWebSocketHandler.WsErrorDto err = (SlotWebSocketHandler.WsErrorDto) env.payload();
        assertThat(err.code()).isEqualTo("INVALID_JSON");
    }

    @Test
    void returnsInvalidMessageWhenTypeMissing() throws Exception {
        handler.handleTextMessage(wsSession, new TextMessage("{\"payload\":{}}"));

        WsEnvelope<?> env = captureSentEnvelope();
        assertThat(env.type()).isEqualTo(WsMessageType.ERROR);
        assertThat(((SlotWebSocketHandler.WsErrorDto) env.payload()).code()).isEqualTo("INVALID_MESSAGE");
    }

    @Test
    void returnsUnknownMessageTypeAndRejectsServerOnlyMessageTypes() throws Exception {
        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"HACK_WIN\",\"requestId\":\"r1\"}"));
        WsEnvelope<?> unknown = captureSentEnvelope();
        assertThat(((SlotWebSocketHandler.WsErrorDto) unknown.payload()).code()).isEqualTo("UNKNOWN_MESSAGE_TYPE");

        broadcaster = mock(WebSocketBroadcaster.class);
        handler = new SlotWebSocketHandler(new ObjectMapper(), gameService, broadcaster, 80L);
        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"SPIN_RESULT\",\"requestId\":\"r2\"}"));
        WsEnvelope<?> unsupported = captureSentEnvelope();
        assertThat(((SlotWebSocketHandler.WsErrorDto) unsupported.payload()).code()).isEqualTo("UNSUPPORTED_ACTION");
    }

    @Test
    void mapsInvalidDepositExceptionToStructuredInvalidDepositError() throws Exception {
        SessionStateView mockSession = sampleSession("sess-1");
        when(gameService.initOrResumeSession(any())).thenReturn(mockSession);
        when(gameService.depositFunds(any())).thenThrow(new InvalidDepositException("Deposit amount must be positive"));

        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"SESSION_INIT\",\"requestId\":\"1\",\"payload\":{}}"));
        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"DEPOSIT\",\"requestId\":\"2\",\"payload\":{\"amount\":0}}"));

        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster, org.mockito.Mockito.times(2)).sendTo(eq("ws-test-1"), captor.capture());

        WsEnvelope<?> depositErr = captor.getAllValues().get(1);
        assertThat(depositErr.type()).isEqualTo(WsMessageType.ERROR);
        assertThat(((SlotWebSocketHandler.WsErrorDto) depositErr.payload()).code()).isEqualTo("INVALID_DEPOSIT");
    }

    @Test
    void handlesGetStateForBoundSession() throws Exception {
        SessionStateView mockSession = sampleSession("sess-bound");
        when(gameService.initOrResumeSession(any())).thenReturn(mockSession);
        when(gameService.getSessionState("sess-bound")).thenReturn(mockSession);

        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"SESSION_INIT\",\"requestId\":\"1\",\"payload\":{}}"));
        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"GET_STATE\",\"requestId\":\"2\",\"payload\":{}}"));

        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster, org.mockito.Mockito.times(2)).sendTo(eq("ws-test-1"), captor.capture());
        assertThat(captor.getAllValues().get(1).type()).isEqualTo(WsMessageType.SESSION_STATE);
        assertThat(captor.getAllValues().get(1).requestId()).isEqualTo("2");
    }

    @Test
    void handlesGetRtpOverWebSocket() throws Exception {
        when(gameService.getRtpSpec()).thenReturn(RtpSpecView.fromConfig(ReelStripConfig.defaultStrips()));

        handler.handleTextMessage(wsSession, new TextMessage("{\"type\":\"GET_RTP\",\"requestId\":\"rtp-1\",\"payload\":{}}"));

        WsEnvelope<?> env = captureSentEnvelope();
        assertThat(env.type()).isEqualTo(WsMessageType.RTP_SPEC);
        assertThat(env.requestId()).isEqualTo("rtp-1");
        RtpSpecView spec = (RtpSpecView) env.payload();
        assertThat(spec.certifiedTotalRtpPercent()).isEqualTo(97.19);
    }

    private WsEnvelope<?> captureSentEnvelope() {
        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster).sendTo(eq("ws-test-1"), captor.capture());
        return captor.getValue();
    }

    private SessionStateView sampleSession(String sessionId) {
        return new SessionStateView(
                sessionId,
                "player-1",
                new BigDecimal("1000.00"),
                new BigDecimal("5.00"),
                new BigDecimal("0.25"),
                List.of(new BigDecimal("5.00")),
                0,
                1,
                0L,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(),
                new JackpotPoolView(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN),
                List.of()
        );
    }
}
