package com.lostslot.domain.event;

import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.WinTier;

import java.time.Instant;

public record SpinCompletedEvent(
        SessionId sessionId,
        PlayerId playerId,
        SpinId spinId,
        Money wagered,
        Money totalWin,
        WinTier winTier,
        boolean freeSpinUsed,
        Instant occurredAt
) implements DomainEvent {
}
