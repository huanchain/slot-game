package com.lostslot.domain;

import com.lostslot.domain.event.BalanceDepositedEvent;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.event.FreeSpinsTriggeredEvent;
import com.lostslot.domain.event.SessionCreatedEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.exception.InsufficientBalanceException;
import com.lostslot.domain.exception.InvalidBetException;
import com.lostslot.domain.exception.InvalidDepositException;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.lostslot.domain.model.valueobject.SymbolType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlotSessionTest {

    @Test
    void enforcesInsufficientBalanceDepositRulesAndRollbackOnSpinFailure() {
        SlotSession session = SlotSession.startNew(
                new PlayerId("tester"), Money.of("2.00"), BetAmount.of(5.00), 20);

        List<DomainEvent> initEvents = session.pullDomainEvents();
        assertThat(initEvents).hasSize(1);
        assertThat(initEvents.getFirst()).isInstanceOf(SessionCreatedEvent.class);

        SlotEngineService engine = new SlotEngineService(ReelStripConfig.defaultStrips(), fixedRng(0, 0.99));
        JackpotPool pool = new JackpotPool();

        assertThatThrownBy(() -> session.playSpin(ctx ->
                engine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool)))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThatThrownBy(() -> session.deposit(Money.ZERO))
                .isInstanceOf(InvalidDepositException.class);
        assertThatThrownBy(() -> session.deposit(Money.of("20000.00")))
                .isInstanceOf(InvalidDepositException.class);

        SlotSession.StateChange dep = session.deposit(Money.of("100.00"));
        assertThat(dep.sessionSnapshot().balance()).isEqualTo(Money.of("102.00"));
        assertThat(dep.domainEvents()).singleElement().isInstanceOf(BalanceDepositedEvent.class);

        // If spin outcome generation throws, session state must remain completely untouched
        assertThatThrownBy(() -> session.playSpin(ctx -> {
            throw new IllegalStateException("RNG hardware fault");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(session.getBalance()).isEqualTo(Money.of("102.00"));
        assertThat(session.getTotalSpins()).isZero();
    }

    @Test
    void triggersFreeSpinsBlocksBetChangeAndEscalatesMultiplier() {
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
        SlotSession.SpinExecution firstExec = session.playSpin(ctx ->
                triggerEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));
        SpinOutcome first = firstExec.outcome();

        assertThat(first.freeSpinUsed()).isFalse();
        assertThat(first.awardedFreeSpins()).isEqualTo(8);
        assertThat(firstExec.sessionSnapshot().freeSpinsRemaining()).isEqualTo(8);
        assertThat(firstExec.sessionSnapshot().freeSpinMultiplier()).isEqualTo(2);

        List<DomainEvent> events = firstExec.domainEvents();
        assertThat(events).anyMatch(FreeSpinsTriggeredEvent.class::isInstance);
        assertThat(events).anyMatch(SpinCompletedEvent.class::isInstance);

        assertThatThrownBy(() -> session.changeBet(BetAmount.of(50.00)))
                .isInstanceOf(InvalidBetException.class);

        Money balanceBeforeFs = session.getBalance();
        SlotEngineService fsEngine = new SlotEngineService(strips, fixedRng(3, 0.99));
        SlotSession.SpinExecution secondExec = session.playSpin(ctx ->
                fsEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));
        SpinOutcome second = secondExec.outcome();

        assertThat(second.freeSpinUsed()).isTrue();
        assertThat(second.appliedMultiplier()).isEqualTo(2);
        assertThat(secondExec.sessionSnapshot().freeSpinsRemaining()).isEqualTo(7);
        assertThat(secondExec.sessionSnapshot().freeSpinMultiplier()).isEqualTo(3);
        assertThat(secondExec.sessionSnapshot().balance()).isEqualTo(balanceBeforeFs.add(second.totalWin()));
    }

    @Test
    void maintainsExactAccountingAndAtomicEventsUnderConcurrentSpins() throws Exception {
        Money startingBalance = Money.of("5000.00");
        SlotSession session = SlotSession.startNew(
                new PlayerId("concurrent-player"), startingBalance, BetAmount.of(5.00), 50);
        session.pullDomainEvents();

        Random seeded = new Random(42L);
        RandomSource syncRandom = new RandomSource() {
            @Override
            public synchronized int nextInt(int bound) {
                return seeded.nextInt(bound);
            }

            @Override
            public synchronized double nextDouble() {
                return seeded.nextDouble();
            }
        };
        SlotEngineService engine = new SlotEngineService(ReelStripConfig.defaultStrips(), syncRandom);
        JackpotPool pool = new JackpotPool();

        int spinCount = 24;
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<SlotSession.SpinExecution>> tasks = new ArrayList<>();
            for (int i = 0; i < spinCount; i++) {
                tasks.add(() -> session.playSpin(ctx ->
                        engine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool)));
            }

            List<Future<SlotSession.SpinExecution>> futures = executor.invokeAll(tasks);
            int totalCompletedEvents = 0;
            for (Future<SlotSession.SpinExecution> future : futures) {
                SlotSession.SpinExecution exec = future.get();
                long completed = exec.domainEvents().stream()
                        .filter(SpinCompletedEvent.class::isInstance)
                        .count();
                assertThat(completed).isEqualTo(1L);
                totalCompletedEvents += (int) completed;
            }

            assertThat(totalCompletedEvents).isEqualTo(spinCount);
            SlotSession.Snapshot finalSnap = session.snapshot();
            assertThat(finalSnap.totalSpins()).isEqualTo(spinCount);
            // Fundamental casino accounting invariant: starting - wagered + won == finalBalance
            Money expectedBalance = startingBalance.subtract(finalSnap.totalWagered()).add(finalSnap.totalWon());
            assertThat(finalSnap.balance()).isEqualTo(expectedBalance);
        } finally {
            executor.shutdownNow();
        }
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
