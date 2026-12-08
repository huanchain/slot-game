package com.lostslot.domain.model.valueobject;

import java.util.List;
import java.util.Objects;

public record SpinOutcome(
        SpinId spinId,
        GridMatrix grid,
        List<Integer> reelStops,
        BetAmount bet,
        boolean freeSpinUsed,
        int appliedMultiplier,
        List<WinningLine> winningLines,
        ScatterWin scatterWin,
        JackpotAward jackpotAward,
        Money lineWinTotal,
        Money scatterWinTotal,
        Money totalWin,
        WinTier winTier,
        int scatterCount
) {
    public SpinOutcome {
        Objects.requireNonNull(spinId, "SpinId cannot be null");
        Objects.requireNonNull(grid, "Grid cannot be null");
        Objects.requireNonNull(reelStops, "Reel stops cannot be null");
        Objects.requireNonNull(bet, "Bet cannot be null");
        Objects.requireNonNull(winningLines, "Winning lines cannot be null");
        Objects.requireNonNull(lineWinTotal, "Line win total cannot be null");
        Objects.requireNonNull(scatterWinTotal, "Scatter win total cannot be null");
        Objects.requireNonNull(totalWin, "Total win cannot be null");
        Objects.requireNonNull(winTier, "Win tier cannot be null");
        reelStops = List.copyOf(reelStops);
        winningLines = List.copyOf(winningLines);
    }

    public boolean isWin() {
        return totalWin.isGreaterThanZero();
    }

    public int awardedFreeSpins() {
        return scatterWin != null ? scatterWin.awardedFreeSpins() : 0;
    }
}
