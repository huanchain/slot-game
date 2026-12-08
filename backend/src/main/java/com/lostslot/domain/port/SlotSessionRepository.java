package com.lostslot.domain.port;

import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.SessionId;

import java.util.Optional;

public interface SlotSessionRepository {

    Optional<SlotSession> findById(SessionId sessionId);

    void save(SlotSession session);
}
