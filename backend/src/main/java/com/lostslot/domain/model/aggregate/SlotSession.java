package com.lostslot.domain.model.aggregate;

import com.lostslot.domain.event.BalanceDepositedEvent;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.event.FreeSpinsTriggeredEvent;
import com.lostslot.domain.event.JackpotWonEvent;
import com.lostslot.domain.event.SessionCreatedEvent;
import com.lostslot.domain.event.SpinCompletedEvent;
import com.lostslot.domain.exception.InsufficientBalanceException;
import com.lostslot.domain.exception.InvalidBetException;
import com.lostslot.domain.model.entity.SpinRecord;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.service.SlotEngineService;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Aggregate Root representing an active player's Lost Slot session.
 * Encapsulates balance, wager rules, free-spin bonus state, escalating multiplier,
 * spin history, and domain event emission.
 */
public class SlotSession {

    public static final int MAX_FREE_SPIN_MULTIPLIER = 5;
    private static final Money MAX_SINGLE_DEPOSIT = Money.of("10000.00");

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

    public synchronized void changeBet(BetAmount newBet) {
        Objects.requireNonNull(newBet, "New bet cannot be null");
        if (freeSpinsRemaining > 0) {
            throw new InvalidBetException("Cannot change bet amount while Free Spins are active");
        }
        this.currentBet = newBet;
    }

    public synchronized void deposit(Money amount) {
        Objects.requireNonNull(amount, "Deposit amount cannot be null");
        if (!amount.isGreaterThanZero()) {
            throw new InvalidBetException("Deposit amount must be positive");
        }
        if (amount.compareTo(MAX_SINGLE_DEPOSIT) > 0) {
            throw new InvalidBetException("Single deposit cannot exceed " + MAX_SINGLE_DEPOSIT);
        }
        this.balance = this.balance.add(amount);
        recordEvent(new BalanceDepositedEvent(sessionId, amount, this.balance, Instant.now()));
    }

    public synchronized SpinOutcome playSpin(SlotEngineService engine, JackpotPool jackpotPool) {
        Objects.requireNonNull(engine, "SlotEngineService cannot be null");
        Objects.requireNonNull(jackpotPool, "JackpotPool cannot be null");

        boolean usingFreeSpin = this.freeSpinsRemaining > 0;
        int spinMultiplier = usingFreeSpin ? this.freeSpinMultiplier : 1;
        Money wagered;

        if (usingFreeSpin) {
            this.freeSpinsRemaining--;
            wagered = Money.ZERO;
        } else {
            Money required = currentBet.totalBet();
            if (!balance.isGreaterThanOrEqual(required)) {
                throw new InsufficientBalanceException(balance, required);
            }
            this.balance = this.balance.subtract(required);
            this.totalWagered = this.totalWagered.add(required);
            jackpotPool.contributeFromWager(required);
            wagered = required;
        }

        SpinOutcome outcome = engine.spin(currentBet, usingFreeSpin, spinMultiplier, jackpotPool);
        Instant now = Instant.now();

        if (outcome.isWin()) {
            this.balance = this.balance.add(outcome.totalWin());
            this.totalWon = this.totalWon.add(outcome.totalWin());
        }

        // Update Free Spins & escalating multiplier rules
        if (usingFreeSpin) {
            if (outcome.isWin() && this.freeSpinMultiplier < MAX_FREE_SPIN_MULTIPLIER) {
                this.freeSpinMultiplier++;
            }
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

        if (outcome.jackpotAward() != null) {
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

        SpinRecord record = SpinRecord.fromOutcome(outcome, wagered, this.balance, now);
        if (history.size() >= maxHistorySize) {
            history.removeLast();
        }
        history.addFirst(record);

        recordEvent(new SpinCompletedEvent(
                sessionId,
                playerId,
                outcome.spinId(),
                wagered,
                outcome.totalWin(),
                outcome.winTier(),
                usingFreeSpin,
                now
        ));

        return outcome;
    }

    public synchronized List<DomainEvent> pullDomainEvents() {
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
