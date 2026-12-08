package com.lostslot.application.dto;

import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.PaylineDefinition;
import com.lostslot.domain.model.valueobject.SymbolType;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public record PaytableView(
        int reels,
        int rows,
        int paylineCount,
        List<BigDecimal> allowedBets,
        List<SymbolPayoutDto> symbols,
        List<PaylineDto> paylines,
        String freeSpinsRule,
        String wildRule,
        String jackpotRule
) {
    public record SymbolPayoutDto(
            String code,
            String displayName,
            String category,
            int payout3,
            int payout4,
            int payout5,
            String payoutBasis
    ) {}

    public record PaylineDto(
            int lineNumber,
            int[] rows,
            String colorHex
    ) {}

    public static PaytableView buildDefault() {
        List<SymbolPayoutDto> symbols = Arrays.stream(SymbolType.values())
                .map(s -> new SymbolPayoutDto(
                        s.getCode(),
                        s.getDisplayName(),
                        s.getCategory().name(),
                        s.getPayout3(),
                        s.getPayout4(),
                        s.getPayout5(),
                        s.isScatter() ? "TOTAL_BET" : "LINE_BET"
                ))
                .toList();

        List<PaylineDto> paylines = PaylineDefinition.ALL_20.stream()
                .map(p -> new PaylineDto(p.lineNumber(), p.rows(), p.colorHex()))
                .toList();

        List<BigDecimal> bets = BetAmount.ALLOWED_BETS.stream()
                .map(m -> m.amount())
                .toList();

        return new PaytableView(
                5,
                3,
                BetAmount.PAYLINE_COUNT,
                bets,
                symbols,
                paylines,
                "3, 4, or 5 Ancient Temple Portals anywhere award 8, 12, or 15 Free Spins starting at 2x (3x for 5 Scatters). Every winning Free Spin raises the Relic Multiplier up to 5x!",
                "Lost Relic Compass (WILD) substitutes for all symbols except SCATTER and pays its own top line prize when higher.",
                "Every paid wager feeds the live MINI, MINOR, MAJOR, and GRAND progressive Lost Relic Jackpots. Higher bets increase Mystery Jackpot frequency, and 5 Wilds on a payline guarantees a Jackpot!"
        );
    }
}
