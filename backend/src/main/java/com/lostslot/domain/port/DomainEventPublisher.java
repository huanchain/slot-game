package com.lostslot.domain.port;

import com.lostslot.domain.event.DomainEvent;

import java.util.List;

public interface DomainEventPublisher {

    void publishAll(List<DomainEvent> events);
}
