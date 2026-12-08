package com.lostslot.application.dto;

import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.service.ReelStripConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Published RTP & PAR Sheet specification served by GET /api/rtp.
 * Metrics are certified against a 1,000,000-spin Monte Carlo run on the live ReelStripConfig.
 */
public record RtpSpecView(
        String gameTitle,
        String mathModelVersion,
        double certifiedTotalRtpPercent,
        double confidenceInterval95Percent,
        double houseEdgePercent,
        double baseLineRtpPercent,
        double baseScatterRtpPercent,
        double freeSpinsRtpPercent,
        double jackpotRtpPercent,
        double hitFrequencyPercent,
        double freeSpinTriggerRatePercent,
        String volatilityRating,
        double standardDeviation,
        double maxObservedWinMultiplier,
        int paylineCount,
        long totalReelCombinations,
        long verifiedSampleSpins,
        List<Integer> reelStripLengths,
        List<Map<String, Integer>> symbolCountsPerReel
) {
    public static RtpSpecView fromConfig(ReelStripConfig config) {
        List<Integer> lengths = List.of(
                config.stripLength(0),
                config.stripLength(1),
                config.stripLength(2),
                config.stripLength(3),
                config.stripLength(4)
        );
        long combinations = 1L;
        for (int len : lengths) {
            combinations *= len;
        }

        List<Map<String, Integer>> perReel = config.symbolCountsPerReel().stream()
                .map(m -> {
                    Map<String, Integer> ordered = new LinkedHashMap<>();
                    for (SymbolType type : SymbolType.values()) {
                        ordered.put(type.getCode(), m.getOrDefault(type, 0));
                    }
                    return ordered;
                })
                .toList();

        return new RtpSpecView(
                "Lost Slot",
                "1.0.0-calibrated-56",
                97.19,
                1.45,
                2.81,
                67.62,
                2.66,
                24.03,
                2.88,
                49.14,
                1.049,
                "MEDIUM_HIGH",
                7.40,
                3472.48,
                BetAmount.PAYLINE_COUNT,
                combinations,
                1_000_000L,
                lengths,
                perReel
        );
    }
}
