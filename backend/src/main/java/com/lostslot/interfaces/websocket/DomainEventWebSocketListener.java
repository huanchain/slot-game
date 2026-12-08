package com.lostslot.interfaces.websocket;

import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.event.JackpotWonEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.model.valueobject.WinTier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Translates DDD Domain Events into real-time WebSocket broadcasts for all connected players.
 */
@Component
public class DomainEventWebSocketListener {

    private final WebSocketBroadcaster broadcaster;
    private final SlotGameApplicationService applicationService;

    public DomainEventWebSocketListener(
            WebSocketBroadcaster broadcaster,
            SlotGameApplicationService applicationService
    ) {
        this.broadcaster = broadcaster;
        this.applicationService = applicationService;
    }

    @EventListener
    public void onSpinCompleted(SpinCompletedEvent event) {
        JackpotPoolView jackpots = applicationService.getJackpots();
        broadcaster.broadcast(WsEnvelope.broadcast(WsMessageType.JACKPOT_UPDATE, jackpots));

        // Avoid emitting a second BIG_WIN_BROADCAST when JackpotWonEvent already announced the jackpot
        if (!event.jackpotWon() && isNotableWin(event.winTier())) {
            broadcaster.broadcast(WsEnvelope.broadcast(
                    WsMessageType.BIG_WIN_BROADCAST,
                    new BigWinTickerDto(
                            event.playerId().value(),
                            event.winTier().name(),
                            event.totalWin().amount(),
                            null,
                            event.occurredAt()
                    )
            ));
        }
    }

    @EventListener
    public void onJackpotWon(JackpotWonEvent event) {
        broadcaster.broadcast(WsEnvelope.broadcast(
                WsMessageType.BIG_WIN_BROADCAST,
                new BigWinTickerDto(
                        event.playerId().value(),
                        "JACKPOT_" + event.tier().name(),
                        event.amount().amount(),
                        event.tier().name(),
                        event.occurredAt()
                )
        ));
    }

    private boolean isNotableWin(WinTier tier) {
        return tier == WinTier.BIG_WIN || tier == WinTier.MEGA_WIN || tier == WinTier.EPIC_WIN;
    }

    public record BigWinTickerDto(
            String playerId,
            String winTier,
            BigDecimal amount,
            String jackpotTier,
            Instant occurredAt
    ) {
    }
}
