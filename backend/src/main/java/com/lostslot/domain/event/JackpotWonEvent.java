package com.lostslot.domain.event;

import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;

import java.time.Instant;

public record JackpotWonEvent(
        SessionId sessionId,
        PlayerId playerId,
        JackpotTier tier,
        Money amount,
        Instant occurredAt
) implements DomainEvent {
}
