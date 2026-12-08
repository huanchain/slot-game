package com.lostslot.domain.model.valueobject;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable statistical Return-To-Player (RTP) and volatility report produced by simulating
 * full Lost Slot rounds (Base Game + triggered Free Spins + Progressive Jackpots).
 */
public record RtpReport(
        long paidSpins,
        long totalFreeSpinsPlayed,
        BetAmount betAmount,
        double totalWagered,
        double totalReturned,
        double baseLineRtpPercent,
        double baseScatterRtpPercent,
        double freeSpinsRtpPercent,
        double jackpotRtpPercent,
        double totalRtpPercent,
        double hitFrequencyPercent,
        double freeSpinTriggerRatePercent,
        double standardDeviation,
        double maxWinMultiplier,
        long bigWinCount,
        long megaWinCount,
        long epicWinCount,
        long jackpotHitCount,
        Map<SymbolType, Double> symbolRtpPercent
) {
    public RtpReport {
        Objects.requireNonNull(betAmount, "BetAmount cannot be null");
        Objects.requireNonNull(symbolRtpPercent, "Symbol RTP map cannot be null");
        symbolRtpPercent = Map.copyOf(symbolRtpPercent);
    }

    /**
     * Returns the 95% confidence interval half-width (in RTP percentage points) for this sample size.
     */
    public double confidenceInterval95Percent() {
        if (paidSpins <= 0) {
            return 0.0;
        }
        return (1.96 * standardDeviation / Math.sqrt(paidSpins)) * 100.0;
    }
}
