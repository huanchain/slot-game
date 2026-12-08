package com.lostslot.domain.event;

import java.time.Instant;

public sealed interface DomainEvent permits
        SessionCreatedEvent,
        SpinCompletedEvent,
        FreeSpinsTriggeredEvent,
        JackpotWonEvent,
        BalanceDepositedEvent {

    Instant occurredAt();
}
