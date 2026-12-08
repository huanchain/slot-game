package com.lostslot.domain.model.valueobject;

import java.util.List;
import java.util.Objects;

public record ScatterWin(
        int scatterCount,
        List<GridPosition> positions,
        Money payout,
        int awardedFreeSpins
) {
    public ScatterWin {
        Objects.requireNonNull(positions, "Positions cannot be null");
        Objects.requireNonNull(payout, "Payout cannot be null");
        positions = List.copyOf(positions);
    }
}
