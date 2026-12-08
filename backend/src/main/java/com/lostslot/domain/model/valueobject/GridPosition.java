package com.lostslot.domain.model.valueobject;

/**
 * 0-based coordinate on the 5x3 slot reel grid (reel: 0..4, row: 0..2).
 */
public record GridPosition(int reel, int row) {
    public GridPosition {
        if (reel < 0 || reel >= GridMatrix.REELS) {
            throw new IllegalArgumentException("Reel index out of bounds: " + reel);
        }
        if (row < 0 || row >= GridMatrix.ROWS) {
            throw new IllegalArgumentException("Row index out of bounds: " + row);
        }
    }
}
