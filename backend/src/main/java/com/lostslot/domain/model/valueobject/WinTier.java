package com.lostslot.domain.model.valueobject;

import java.math.BigDecimal;
import java.util.Objects;

public enum WinTier {
    NONE,
    WIN,
    BIG_WIN,
    MEGA_WIN,
    EPIC_WIN;

    private static final BigDecimal BIG_THRESHOLD  = BigDecimal.valueOf(10);
    private static final BigDecimal MEGA_THRESHOLD = BigDecimal.valueOf(25);
    private static final BigDecimal EPIC_THRESHOLD = BigDecimal.valueOf(50);

    public static WinTier classify(Money totalWin, Money totalBet) {
        Objects.requireNonNull(totalWin, "Total win cannot be null");
        Objects.requireNonNull(totalBet, "Total bet cannot be null");

        if (!totalWin.isGreaterThanZero()) {
            return NONE;
        }
        if (!totalBet.isGreaterThanZero()) {
            return WIN;
        }
        BigDecimal win = totalWin.amount();
        BigDecimal bet = totalBet.amount();

        // Exact multiplication avoids division rounding inflation at boundaries (e.g. 9.995x -> 10x)
        if (win.compareTo(bet.multiply(EPIC_THRESHOLD)) >= 0) {
            return EPIC_WIN;
        }
        if (win.compareTo(bet.multiply(MEGA_THRESHOLD)) >= 0) {
            return MEGA_WIN;
        }
        if (win.compareTo(bet.multiply(BIG_THRESHOLD)) >= 0) {
            return BIG_WIN;
        }
        return WIN;
    }
}
