package com.lostslot.domain.model.valueobject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Immutable 5-reel by 3-row symbol grid stored column-major: reels.get(reelIndex).get(rowIndex).
 */
public record GridMatrix(List<List<SymbolType>> reels) {

    public static final int REELS = 5;
    public static final int ROWS = 3;

    public GridMatrix {
        Objects.requireNonNull(reels, "Reels cannot be null");
        if (reels.size() != REELS) {
            throw new IllegalArgumentException("GridMatrix must have exactly " + REELS + " reels");
        }
        List<List<SymbolType>> immutableReels = new ArrayList<>(REELS);
        for (List<SymbolType> col : reels) {
            Objects.requireNonNull(col, "Reel column cannot be null");
            if (col.size() != ROWS) {
                throw new IllegalArgumentException("Each reel column must have exactly " + ROWS + " rows");
            }
            for (SymbolType symbol : col) {
                Objects.requireNonNull(symbol, "Grid cell symbol cannot be null");
            }
            immutableReels.add(List.copyOf(col));
        }
        reels = List.copyOf(immutableReels);
    }

    public SymbolType at(int reel, int row) {
        return reels.get(reel).get(row);
    }

    public List<GridPosition> findPositionsOf(SymbolType target) {
        List<GridPosition> positions = new ArrayList<>();
        for (int reel = 0; reel < REELS; reel++) {
            for (int row = 0; row < ROWS; row++) {
                if (at(reel, row) == target) {
                    positions.add(new GridPosition(reel, row));
                }
            }
        }
        return List.copyOf(positions);
    }
}
