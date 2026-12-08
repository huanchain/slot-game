package com.lostslot.domain.event;

import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;

import java.time.Instant;

public record SessionCreatedEvent(
        SessionId sessionId,
        PlayerId playerId,
        Money initialBalance,
        Instant occurredAt
) implements DomainEvent {
}
