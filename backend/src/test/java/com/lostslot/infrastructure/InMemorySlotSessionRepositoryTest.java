package com.lostslot.infrastructure;

import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.infrastructure.persistence.InMemorySlotSessionRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InMemorySlotSessionRepositoryTest {

    @Test
    void savesFindsAndEvictsOldestSessionsWhenExceedingMaxCapacity() throws InterruptedException {
        // Constructor clamps min maxSessions to 10
        InMemorySlotSessionRepository repo = new InMemorySlotSessionRepository(10, 60);

        List<SlotSession> sessions = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            SlotSession s = SlotSession.startNew(
                    new PlayerId("p-" + i), Money.of("100.00"), BetAmount.defaultBet(), 10);
            repo.save(s);
            sessions.add(s);
            Thread.sleep(2);
        }

        // Oldest 2 sessions should have been evicted while newest 10 remain
        assertThat(repo.findById(sessions.get(0).getSessionId())).isEmpty();
        assertThat(repo.findById(sessions.get(1).getSessionId())).isEmpty();
        assertThat(repo.findById(sessions.get(11).getSessionId())).isPresent();
    }

    @Test
    void touchingSessionRefreshesAccessRecencyBeforeEviction() throws InterruptedException {
        InMemorySlotSessionRepository repo = new InMemorySlotSessionRepository(10, 60);

        SlotSession favored = SlotSession.startNew(
                new PlayerId("favored"), Money.of("100.00"), BetAmount.defaultBet(), 10);
        repo.save(favored);
        Thread.sleep(3);

        List<SlotSession> others = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            SlotSession s = SlotSession.startNew(
                    new PlayerId("other-" + i), Money.of("100.00"), BetAmount.defaultBet(), 10);
            repo.save(s);
            others.add(s);
            Thread.sleep(2);
        }

        // Touch favored session so it becomes the most recently accessed
        assertThat(repo.findById(favored.getSessionId())).isPresent();
        Thread.sleep(3);

        // Save 11th session -> should evict others.get(0), NOT favored!
        SlotSession newest = SlotSession.startNew(
                new PlayerId("newest"), Money.of("100.00"), BetAmount.defaultBet(), 10);
        repo.save(newest);

        assertThat(repo.findById(favored.getSessionId())).isPresent();
        assertThat(repo.findById(others.getFirst().getSessionId())).isEmpty();
    }
}
