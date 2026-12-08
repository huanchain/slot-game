package com.lostslot.infrastructure.persistence;

import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.port.SlotSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded, TTL-evicting in-memory repository for SlotSession aggregates to prevent unbounded heap growth.
 */
@Repository
public class InMemorySlotSessionRepository implements SlotSessionRepository {

    private record Entry(SlotSession session, Instant lastAccessed) {}

    private final ConcurrentHashMap<SessionId, Entry> store = new ConcurrentHashMap<>();
    private final int maxSessions;
    private final Duration sessionTtl;

    public InMemorySlotSessionRepository(
            @Value("${lostslot.game.max-sessions:10000}") int maxSessions,
            @Value("${lostslot.game.session-ttl-minutes:120}") long sessionTtlMinutes
    ) {
        this.maxSessions = Math.max(10, maxSessions);
        this.sessionTtl = Duration.ofMinutes(Math.max(1, sessionTtlMinutes));
    }

    @Override
    public Optional<SlotSession> findById(SessionId sessionId) {
        Entry entry = store.get(sessionId);
        if (entry == null) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        if (entry.lastAccessed().plus(sessionTtl).isBefore(now)) {
            store.remove(sessionId, entry);
            return Optional.empty();
        }
        store.put(sessionId, new Entry(entry.session(), now));
        return Optional.of(entry.session());
    }

    @Override
    public void save(SlotSession session) {
        Instant now = Instant.now();
        store.put(session.getSessionId(), new Entry(session, now));
        if (store.size() > maxSessions) {
            evictExpiredAndOldest(now);
        }
    }

    private void evictExpiredAndOldest(Instant now) {
        store.entrySet().removeIf(e -> e.getValue().lastAccessed().plus(sessionTtl).isBefore(now));
        while (store.size() > maxSessions) {
            Optional<SessionId> oldestKey = store.entrySet().stream()
                    .min(Comparator.comparing(e -> e.getValue().lastAccessed()))
                    .map(Map.Entry::getKey);
            if (oldestKey.isEmpty()) {
                break;
            }
            store.remove(oldestKey.get());
        }
    }
}
