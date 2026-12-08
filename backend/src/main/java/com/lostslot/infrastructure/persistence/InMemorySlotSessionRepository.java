package com.lostslot.infrastructure.persistence;

import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.port.SlotSessionRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemorySlotSessionRepository implements SlotSessionRepository {

    private final ConcurrentHashMap<SessionId, SlotSession> store = new ConcurrentHashMap<>();

    @Override
    public Optional<SlotSession> findById(SessionId sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }

    @Override
    public void save(SlotSession session) {
        store.put(session.getSessionId(), session);
    }
}
