package com.lostslot.domain.model.valueobject;

import com.lostslot.domain.exception.InvalidBetException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Value Object representing a valid total wager across all 20 paylines.
 */
public record BetAmount(Money totalBet) {

    public static final int PAYLINE_COUNT = 20;

    public static final List<Money> ALLOWED_BETS = List.of(
            Money.of("1.00"),
            Money.of("2.00"),
            Money.of("5.00"),
            Money.of("10.00"),
            Money.of("20.00"),
            Money.of("50.00"),
            Money.of("100.00")
    );

    public BetAmount {
        Objects.requireNonNull(totalBet, "Total bet cannot be null");
        if (!ALLOWED_BETS.contains(totalBet)) {
            throw new InvalidBetException("Bet amount " + totalBet + " is not in allowed levels: " + ALLOWED_BETS);
        }
    }

    public static BetAmount of(BigDecimal amount) {
        return new BetAmount(Money.of(amount));
    }

    public static BetAmount of(double amount) {
        return new BetAmount(Money.of(amount));
    }

    public static BetAmount defaultBet() {
        return new BetAmount(Money.of("5.00"));
    }

    public Money lineBet() {
        return totalBet.divideBy(PAYLINE_COUNT);
    }
}
