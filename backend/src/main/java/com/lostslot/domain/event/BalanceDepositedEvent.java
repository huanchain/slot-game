package com.lostslot.domain.event;

import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.SessionId;

import java.time.Instant;

public record BalanceDepositedEvent(
        SessionId sessionId,
        Money depositedAmount,
        Money newBalance,
        Instant occurredAt
) implements DomainEvent {
}
