package com.lostslot.domain.model.valueobject;

import java.util.List;
import java.util.Objects;

public record WinningLine(
        int paylineNumber,
        String colorHex,
        SymbolType matchedSymbol,
        int matchCount,
        List<GridPosition> positions,
        Money payout,
        int appliedMultiplier
) {
    public WinningLine {
        Objects.requireNonNull(matchedSymbol, "Matched symbol cannot be null");
        Objects.requireNonNull(positions, "Positions cannot be null");
        Objects.requireNonNull(payout, "Payout cannot be null");
        positions = List.copyOf(positions);
    }
}
