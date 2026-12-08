package com.lostslot.domain.event;

import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinId;

import java.time.Instant;

public record FreeSpinsTriggeredEvent(
        SessionId sessionId,
        PlayerId playerId,
        SpinId spinId,
        int scatterCount,
        int awardedFreeSpins,
        int totalFreeSpinsRemaining,
        Instant occurredAt
) implements DomainEvent {
}
