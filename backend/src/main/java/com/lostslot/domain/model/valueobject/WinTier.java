package com.lostslot.domain.model.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum WinTier {
    NONE,
    WIN,
    BIG_WIN,
    MEGA_WIN,
    EPIC_WIN;

    public static WinTier classify(Money totalWin, Money totalBet) {
        if (!totalWin.isGreaterThanZero()) {
            return NONE;
        }
        if (!totalBet.isGreaterThanZero()) {
            return WIN;
        }
        BigDecimal ratio = totalWin.amount().divide(totalBet.amount(), 2, RoundingMode.HALF_UP);
        if (ratio.compareTo(BigDecimal.valueOf(50)) >= 0) {
            return EPIC_WIN;
        }
        if (ratio.compareTo(BigDecimal.valueOf(25)) >= 0) {
            return MEGA_WIN;
        }
        if (ratio.compareTo(BigDecimal.valueOf(10)) >= 0) {
            return BIG_WIN;
        }
        return WIN;
    }
}
