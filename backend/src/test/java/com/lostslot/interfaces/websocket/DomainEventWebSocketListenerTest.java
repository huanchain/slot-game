package com.lostslot.interfaces.websocket;

import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.event.JackpotWonEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.WinTier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DomainEventWebSocketListenerTest {

    private WebSocketBroadcaster broadcaster;
    private SlotGameApplicationService appService;
    private DomainEventWebSocketListener listener;

    @BeforeEach
    void setUp() {
        broadcaster = mock(WebSocketBroadcaster.class);
        appService = mock(SlotGameApplicationService.class);
        when(appService.getJackpots()).thenReturn(new JackpotPoolView(
                new BigDecimal("50.06"),
                new BigDecimal("250.05"),
                new BigDecimal("1500.05"),
                new BigDecimal("10000.04")
        ));
        listener = new DomainEventWebSocketListener(broadcaster, appService);
    }

    @Test
    void regularWinSpinBroadcastsOnlyJackpotUpdate() {
        listener.onSpinCompleted(new SpinCompletedEvent(
                SessionId.generate(), new PlayerId("p1"), SpinId.generate(),
                Money.of("5.00"), Money.of("10.00"), WinTier.WIN, false, false, Instant.now()
        ));

        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster, times(1)).broadcast(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(WsMessageType.JACKPOT_UPDATE);
    }

    @Test
    void bigWinWithoutJackpotBroadcastsJackpotUpdateAndBigWinTicker() {
        listener.onSpinCompleted(new SpinCompletedEvent(
                SessionId.generate(), new PlayerId("lucky"), SpinId.generate(),
                Money.of("10.00"), Money.of("250.00"), WinTier.MEGA_WIN, false, false, Instant.now()
        ));

        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster, times(2)).broadcast(captor.capture());

        List<WsEnvelope<?>> sent = captor.getAllValues();
        assertThat(sent.get(0).type()).isEqualTo(WsMessageType.JACKPOT_UPDATE);
        assertThat(sent.get(1).type()).isEqualTo(WsMessageType.BIG_WIN_BROADCAST);
        DomainEventWebSocketListener.BigWinTickerDto ticker =
                (DomainEventWebSocketListener.BigWinTickerDto) sent.get(1).payload();
        assertThat(ticker.winTier()).isEqualTo("MEGA_WIN");
        assertThat(ticker.jackpotTier()).isNull();
    }

    @Test
    void jackpotSpinEmitsExactlyOneBigWinBroadcastWithoutOverwritingTicker() {
        SessionId sid = SessionId.generate();
        PlayerId pid = new PlayerId("whale");
        Instant now = Instant.now();

        listener.onJackpotWon(new JackpotWonEvent(sid, pid, JackpotTier.GRAND, Money.of("10050.00"), now));
        listener.onSpinCompleted(new SpinCompletedEvent(
                sid, pid, SpinId.generate(), Money.of("20.00"), Money.of("10050.00"),
                WinTier.EPIC_WIN, false, true, now
        ));

        ArgumentCaptor<WsEnvelope<?>> captor = ArgumentCaptor.forClass(WsEnvelope.class);
        verify(broadcaster, times(2)).broadcast(captor.capture());

        List<WsEnvelope<?>> sent = captor.getAllValues();
        assertThat(sent.get(0).type()).isEqualTo(WsMessageType.BIG_WIN_BROADCAST);
        DomainEventWebSocketListener.BigWinTickerDto ticker =
                (DomainEventWebSocketListener.BigWinTickerDto) sent.get(0).payload();
        assertThat(ticker.winTier()).isEqualTo("JACKPOT_GRAND");
        assertThat(ticker.jackpotTier()).isEqualTo("GRAND");

        assertThat(sent.get(1).type()).isEqualTo(WsMessageType.JACKPOT_UPDATE);
    }
}
