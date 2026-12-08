package com.lostslot.domain;

import com.lostslot.domain.event.BalanceDepositedEvent;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.event.FreeSpinsTriggeredEvent;
import com.lostslot.domain.event.SessionCreatedEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.exception.InsufficientBalanceException;
import com.lostslot.domain.exception.InvalidBetException;
import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.port.RandomSource;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.SlotEngineService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.lostslot.domain.model.valueobject.SymbolType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlotSessionTest {

    @Test
    void enforcesInsufficientBalanceAndEmitsSessionEvents() {
        SlotSession session = SlotSession.startNew(
                new PlayerId("tester"), Money.of("2.00"), BetAmount.of(5.00), 20);

        List<DomainEvent> initEvents = session.pullDomainEvents();
        assertThat(initEvents).hasSize(1);
        assertThat(initEvents.getFirst()).isInstanceOf(SessionCreatedEvent.class);

        SlotEngineService engine = new SlotEngineService(ReelStripConfig.defaultStrips(), fixedRng(0, 0.99));
        JackpotPool pool = new JackpotPool();

        assertThatThrownBy(() -> session.playSpin(engine, pool))
                .isInstanceOf(InsufficientBalanceException.class);

        session.deposit(Money.of("100.00"));
        assertThat(session.getBalance()).isEqualTo(Money.of("102.00"));
        assertThat(session.pullDomainEvents()).singleElement().isInstanceOf(BalanceDepositedEvent.class);
    }

    @Test
    void triggersFreeSpinsBlocksBetChangeAndEscalatesMultiplier() {
        // Custom 5 strips: stop 0 produces 3 SCATTERs + middle-row 3x IDOL win;
        // stop 3 produces middle-row 3x EXPLORER win without scatters.
        List<SymbolType> s1 = List.of(SCATTER, IDOL, ACE,  ACE, EXPLORER, KING);
        List<SymbolType> s2 = List.of(QUEEN,   IDOL, KING, KING, EXPLORER, QUEEN);
        List<SymbolType> s3 = List.of(SCATTER, IDOL, JACK, JACK, EXPLORER, ACE);
        List<SymbolType> s4 = List.of(KING,    ACE,  QUEEN, QUEEN, ACE,    KING);
        List<SymbolType> s5 = List.of(SCATTER, KING, JACK, JACK,  QUEEN,   ACE);

        ReelStripConfig strips = new ReelStripConfig(List.of(s1, s2, s3, s4, s5));
        SlotSession session = SlotSession.startNew(
                new PlayerId("explorer"), Money.of("100.00"), BetAmount.of(20.00), 20);
        session.pullDomainEvents();
        JackpotPool pool = new JackpotPool();

        // Paid spin at stop 0 -> triggers 8 Free Spins with 2x multiplier
        SlotEngineService triggerEngine = new SlotEngineService(strips, fixedRng(0, 0.99));
        SpinOutcome first = session.playSpin(triggerEngine, pool);

        assertThat(first.freeSpinUsed()).isFalse();
        assertThat(first.awardedFreeSpins()).isEqualTo(8);
        assertThat(session.getFreeSpinsRemaining()).isEqualTo(8);
        assertThat(session.getFreeSpinMultiplier()).isEqualTo(2);

        List<DomainEvent> events = session.pullDomainEvents();
        assertThat(events).anyMatch(FreeSpinsTriggeredEvent.class::isInstance);
        assertThat(events).anyMatch(SpinCompletedEvent.class::isInstance);

        // Cannot change bet while in Free Spins
        assertThatThrownBy(() -> session.changeBet(BetAmount.of(50.00)))
                .isInstanceOf(InvalidBetException.class);

        // Execute Free Spin at stop 3 -> free (no wager deducted), 2x multiplier applied, escalates to 3x!
        Money balanceBeforeFs = session.getBalance();
        SlotEngineService fsEngine = new SlotEngineService(strips, fixedRng(3, 0.99));
        SpinOutcome second = session.playSpin(fsEngine, pool);

        assertThat(second.freeSpinUsed()).isTrue();
        assertThat(second.appliedMultiplier()).isEqualTo(2);
        assertThat(session.getFreeSpinsRemaining()).isEqualTo(7);
        assertThat(session.getFreeSpinMultiplier()).isEqualTo(3);
        assertThat(session.getBalance()).isEqualTo(balanceBeforeFs.add(second.totalWin()));
    }

    private RandomSource fixedRng(int stopIndex, double doubleVal) {
        return new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return stopIndex % bound;
            }

            @Override
            public double nextDouble() {
                return doubleVal;
            }
        };
    }
}
