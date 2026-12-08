package com.lostslot.domain;

import com.lostslot.domain.event.BalanceDepositedEvent;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.event.FreeSpinsTriggeredEvent;
import com.lostslot.domain.event.JackpotWonEvent;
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
    void triggersFreeSpinsRetriggersCapsMultiplierAt5xAndResetsAfterBonusEnds() {
        // Stop 0: 3 SCATTERs + 3x IDOL; Stop 3: 3x EXPLORER win without scatters
        List<SymbolType> s1 = List.of(SCATTER, IDOL, ACE,  ACE,   EXPLORER, KING);
        List<SymbolType> s2 = List.of(QUEEN,   IDOL, KING, KING,  EXPLORER, QUEEN);
        List<SymbolType> s3 = List.of(SCATTER, IDOL, JACK, JACK,  EXPLORER, ACE);
        List<SymbolType> s4 = List.of(KING,    ACE,  QUEEN, QUEEN, ACE,     KING);
        List<SymbolType> s5 = List.of(SCATTER, KING, JACK, JACK,  QUEEN,    ACE);

        ReelStripConfig strips = new ReelStripConfig(List.of(s1, s2, s3, s4, s5));
        SlotSession session = SlotSession.startNew(
                new PlayerId("explorer"), Money.of("100.00"), BetAmount.of(20.00), 20);
        session.pullDomainEvents();
        JackpotPool pool = new JackpotPool();

        // Paid spin at stop 0 -> triggers 8 Free Spins at 2x multiplier
        SlotEngineService triggerEngine = new SlotEngineService(strips, fixedRng(0, 0.99));
        SlotSession.SpinExecution firstExec = session.playSpin(ctx ->
                triggerEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));

        assertThat(firstExec.outcome().freeSpinUsed()).isFalse();
        assertThat(firstExec.outcome().awardedFreeSpins()).isEqualTo(8);
        assertThat(firstExec.sessionSnapshot().freeSpinsRemaining()).isEqualTo(8);
        assertThat(firstExec.sessionSnapshot().freeSpinMultiplier()).isEqualTo(2);
        assertThat(firstExec.domainEvents()).anyMatch(FreeSpinsTriggeredEvent.class::isInstance);

        assertThatThrownBy(() -> session.changeBet(BetAmount.of(50.00)))
                .isInstanceOf(InvalidBetException.class);

        // Retrigger on Free Spin #1: uses 1 FS, wins + escalates 2x -> 3x, adds +8 FS (= 15 left)
        SlotSession.SpinExecution retriggerExec = session.playSpin(ctx ->
                triggerEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));
        assertThat(retriggerExec.outcome().freeSpinUsed()).isTrue();
        assertThat(retriggerExec.sessionSnapshot().freeSpinsRemaining()).isEqualTo(15);
        assertThat(retriggerExec.sessionSnapshot().freeSpinMultiplier()).isEqualTo(3);

        // Play out remaining 15 free spins with winning outcomes -> caps at 5x, then resets to 1x at 0 left
        SlotEngineService fsWinEngine = new SlotEngineService(strips, fixedRng(3, 0.99));
        int peakMultiplier = 0;
        for (int i = 0; i < 15; i++) {
            SlotSession.SpinExecution exec = session.playSpin(ctx ->
                    fsWinEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));
            peakMultiplier = Math.max(peakMultiplier, exec.outcome().appliedMultiplier());
        }

        assertThat(peakMultiplier).isEqualTo(SlotSession.MAX_FREE_SPIN_MULTIPLIER);
        assertThat(session.getFreeSpinsRemaining()).isZero();
        assertThat(session.getFreeSpinMultiplier()).isEqualTo(1);

        // Bet change is allowed again once Free Spins end
        SlotSession.Snapshot changed = session.changeBet(BetAmount.of(50.00));
        assertThat(changed.currentBet()).isEqualTo(BetAmount.of(50.00));
    }

    @Test
    void capsSpinHistoryFifoAndMarksJackpotWonOnEvents() {
        // 5 Wilds across middle row -> guaranteed jackpot win!
        List<SymbolType> wildReel = List.of(ACE, WILD, KING);
        ReelStripConfig wildStrips = new ReelStripConfig(List.of(wildReel, wildReel, wildReel, wildReel, wildReel));
        SlotEngineService wildEngine = new SlotEngineService(wildStrips, fixedRng(0, 0.50));

        // min maxHistorySize is clamped to 5
        SlotSession session = SlotSession.startNew(
                new PlayerId("vip"), Money.of("500.00"), BetAmount.of(5.00), 5);
        session.pullDomainEvents();
        JackpotPool pool = new JackpotPool();

        SlotSession.SpinExecution jpExec = session.playSpin(ctx ->
                wildEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));

        assertThat(jpExec.domainEvents()).anyMatch(JackpotWonEvent.class::isInstance);
        SpinCompletedEvent completed = jpExec.domainEvents().stream()
                .filter(SpinCompletedEvent.class::isInstance)
                .map(SpinCompletedEvent.class::cast)
                .findFirst()
                .orElseThrow();
        assertThat(completed.jackpotWon()).isTrue();

        // Execute 7 more spins -> history size must stay capped at 5
        for (int i = 0; i < 7; i++) {
            session.playSpin(ctx -> wildEngine.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), pool));
        }
        assertThat(session.getTotalSpins()).isEqualTo(8L);
        assertThat(session.getHistory()).hasSize(5);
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
