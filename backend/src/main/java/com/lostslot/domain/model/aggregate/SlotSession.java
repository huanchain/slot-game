package com.lostslot.domain.model.aggregate;

import com.lostslot.domain.event.BalanceDepositedEvent;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.event.FreeSpinsTriggeredEvent;
import com.lostslot.domain.event.JackpotWonEvent;
import com.lostslot.domain.event.SessionCreatedEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.exception.InsufficientBalanceException;
import com.lostslot.domain.exception.InvalidBetException;
import com.lostslot.domain.exception.InvalidDepositException;
import com.lostslot.domain.model.entity.SpinRecord;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinOutcome;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Aggregate Root representing an active player's Lost Slot session.
 * Fully decoupled from other aggregates (such as JackpotPool) and domain services:
 * coordinates atomic spin execution via a pure SpinContext callback so state transitions,
 * event extraction, and immutable snapshot creation occur under one consistent lock.
 */
public class SlotSession {

    public static final int MAX_FREE_SPIN_MULTIPLIER = 5;
    private static final Money MAX_SINGLE_DEPOSIT = Money.of("10000.00");

    public record SpinContext(BetAmount bet, boolean freeSpinUsed, int activeMultiplier) {}

    public record Snapshot(
            SessionId sessionId,
            PlayerId playerId,
            Money balance,
            BetAmount currentBet,
            int freeSpinsRemaining,
            int freeSpinMultiplier,
            long totalSpins,
            Money totalWagered,
            Money totalWon,
            SpinOutcome lastOutcome,
            List<SpinRecord> history
    ) {}

    public record SpinExecution(
            SpinOutcome outcome,
            Snapshot sessionSnapshot,
            List<DomainEvent> domainEvents
    ) {}

    public record StateChange(
            Snapshot sessionSnapshot,
            List<DomainEvent> domainEvents
    ) {}

    private final SessionId sessionId;
    private final PlayerId playerId;
    private final int maxHistorySize;
    private Money balance;
    private BetAmount currentBet;
    private int freeSpinsRemaining;
    private int freeSpinMultiplier;
    private long totalSpins;
    private Money totalWagered;
    private Money totalWon;
    private SpinOutcome lastOutcome;
    private final Deque<SpinRecord> history;
    private final List<DomainEvent> pendingEvents;

    private SlotSession(
            SessionId sessionId,
            PlayerId playerId,
            Money initialBalance,
            BetAmount initialBet,
            int maxHistorySize
    ) {
        this.sessionId = Objects.requireNonNull(sessionId, "SessionId cannot be null");
        this.playerId = Objects.requireNonNull(playerId, "PlayerId cannot be null");
        this.balance = Objects.requireNonNull(initialBalance, "Initial balance cannot be null");
        this.currentBet = Objects.requireNonNull(initialBet, "Initial bet cannot be null");
        this.maxHistorySize = Math.max(5, maxHistorySize);
        this.freeSpinsRemaining = 0;
        this.freeSpinMultiplier = 1;
        this.totalSpins = 0;
        this.totalWagered = Money.ZERO;
        this.totalWon = Money.ZERO;
        this.history = new ArrayDeque<>(this.maxHistorySize);
        this.pendingEvents = new ArrayList<>();
    }

    public static SlotSession startNew(
            PlayerId playerId,
            Money initialBalance,
            BetAmount initialBet,
            int maxHistorySize
    ) {
        SessionId id = SessionId.generate();
        SlotSession session = new SlotSession(id, playerId, initialBalance, initialBet, maxHistorySize);
        session.recordEvent(new SessionCreatedEvent(id, playerId, initialBalance, Instant.now()));
        return session;
    }

    public synchronized Snapshot changeBet(BetAmount newBet) {
        Objects.requireNonNull(newBet, "New bet cannot be null");
        if (freeSpinsRemaining > 0) {
            throw new InvalidBetException("Cannot change bet amount while Free Spins are active");
        }
        this.currentBet = newBet;
        return captureSnapshot();
    }

    public synchronized StateChange deposit(Money amount) {
        Objects.requireNonNull(amount, "Deposit amount cannot be null");
        if (!amount.isGreaterThanZero()) {
            throw new InvalidDepositException("Deposit amount must be positive");
        }
        if (amount.compareTo(MAX_SINGLE_DEPOSIT) > 0) {
            throw new InvalidDepositException("Single deposit cannot exceed " + MAX_SINGLE_DEPOSIT);
        }
        this.balance = this.balance.add(amount);
        recordEvent(new BalanceDepositedEvent(sessionId, amount, this.balance, Instant.now()));
        return new StateChange(captureSnapshot(), pullDomainEventsInternal());
    }

    /**
     * Atomically validates wager/free-spin invariants, delegates spin outcome generation,
     * applies balance/bonus transitions only after outcome succeeds, and returns a consistent
     * immutable snapshot together with the emitted domain events.
     */
    public synchronized SpinExecution playSpin(Function<SpinContext, SpinOutcome> spinRunner) {
        Objects.requireNonNull(spinRunner, "Spin runner cannot be null");

        boolean usingFreeSpin = this.freeSpinsRemaining > 0;
        int spinMultiplier = usingFreeSpin ? this.freeSpinMultiplier : 1;
        Money requiredWager = usingFreeSpin ? Money.ZERO : this.currentBet.totalBet();

        if (!usingFreeSpin && !this.balance.isGreaterThanOrEqual(requiredWager)) {
            throw new InsufficientBalanceException(this.balance, requiredWager);
        }

        // Compute outcome BEFORE mutating aggregate state so failures never corrupt balance
        SpinOutcome outcome = Objects.requireNonNull(
                spinRunner.apply(new SpinContext(this.currentBet, usingFreeSpin, spinMultiplier)),
                "SpinOutcome cannot be null"
        );
        Instant now = Instant.now();

        if (usingFreeSpin) {
            this.freeSpinsRemaining--;
        } else {
            this.balance = this.balance.subtract(requiredWager);
            this.totalWagered = this.totalWagered.add(requiredWager);
        }

        if (outcome.isWin()) {
            this.balance = this.balance.add(outcome.totalWin());
            this.totalWon = this.totalWon.add(outcome.totalWin());
        }

        if (usingFreeSpin && outcome.isWin() && this.freeSpinMultiplier < MAX_FREE_SPIN_MULTIPLIER) {
            this.freeSpinMultiplier++;
        }

        if (outcome.awardedFreeSpins() > 0) {
            boolean freshTrigger = !usingFreeSpin && this.freeSpinsRemaining == 0;
            this.freeSpinsRemaining += outcome.awardedFreeSpins();
            if (freshTrigger) {
                this.freeSpinMultiplier = outcome.scatterCount() >= 5 ? 3 : 2;
            }
            recordEvent(new FreeSpinsTriggeredEvent(
                    sessionId,
                    playerId,
                    outcome.spinId(),
                    outcome.scatterCount(),
                    outcome.awardedFreeSpins(),
                    this.freeSpinsRemaining,
                    now
            ));
        }

        if (this.freeSpinsRemaining == 0) {
            this.freeSpinMultiplier = 1;
        }

        boolean jackpotWon = outcome.jackpotAward() != null;
        if (jackpotWon) {
            recordEvent(new JackpotWonEvent(
                    sessionId,
                    playerId,
                    outcome.jackpotAward().tier(),
                    outcome.jackpotAward().amount(),
                    now
            ));
        }

        this.totalSpins++;
        this.lastOutcome = outcome;

        SpinRecord record = SpinRecord.fromOutcome(outcome, requiredWager, this.balance, now);
        if (history.size() >= maxHistorySize) {
            history.removeLast();
        }
        history.addFirst(record);

        recordEvent(new SpinCompletedEvent(
                sessionId,
                playerId,
                outcome.spinId(),
                requiredWager,
                outcome.totalWin(),
                outcome.winTier(),
                usingFreeSpin,
                jackpotWon,
                now
        ));

        return new SpinExecution(outcome, captureSnapshot(), pullDomainEventsInternal());
    }

    public synchronized Snapshot snapshot() {
        return captureSnapshot();
    }

    public synchronized List<DomainEvent> pullDomainEvents() {
        return pullDomainEventsInternal();
    }

    private Snapshot captureSnapshot() {
        return new Snapshot(
                sessionId,
                playerId,
                balance,
                currentBet,
                freeSpinsRemaining,
                freeSpinMultiplier,
                totalSpins,
                totalWagered,
                totalWon,
                lastOutcome,
                List.copyOf(history)
        );
    }

    private List<DomainEvent> pullDomainEventsInternal() {
        List<DomainEvent> events = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    private void recordEvent(DomainEvent event) {
        pendingEvents.add(event);
    }

    public SessionId getSessionId() {
        return sessionId;
    }

    public PlayerId getPlayerId() {
        return playerId;
    }

    public synchronized Money getBalance() {
        return balance;
    }

    public synchronized BetAmount getCurrentBet() {
        return currentBet;
    }

    public synchronized int getFreeSpinsRemaining() {
        return freeSpinsRemaining;
    }

    public synchronized int getFreeSpinMultiplier() {
        return freeSpinMultiplier;
    }

    public synchronized long getTotalSpins() {
        return totalSpins;
    }

    public synchronized Money getTotalWagered() {
        return totalWagered;
    }

    public synchronized Money getTotalWon() {
        return totalWon;
    }

    public synchronized SpinOutcome getLastOutcome() {
        return lastOutcome;
    }

    public synchronized List<SpinRecord> getHistory() {
        return List.copyOf(history);
    }
}
