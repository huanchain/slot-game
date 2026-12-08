package com.lostslot.domain.model.valueobject;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Defines one of the 20 active 5x3 paylines (each array holds row index 0..2 for reels 0..4).
 */
public record PaylineDefinition(int lineNumber, int[] rows, String colorHex) {

    public static final List<PaylineDefinition> ALL_20 = List.of(
            new PaylineDefinition(1,  new int[]{1, 1, 1, 1, 1}, "#FFD700"),
            new PaylineDefinition(2,  new int[]{0, 0, 0, 0, 0}, "#10B981"),
            new PaylineDefinition(3,  new int[]{2, 2, 2, 2, 2}, "#F59E0B"),
            new PaylineDefinition(4,  new int[]{0, 1, 2, 1, 0}, "#06B6D4"),
            new PaylineDefinition(5,  new int[]{2, 1, 0, 1, 2}, "#EC4899"),
            new PaylineDefinition(6,  new int[]{0, 0, 1, 0, 0}, "#8B5CF6"),
            new PaylineDefinition(7,  new int[]{2, 2, 1, 2, 2}, "#3B82F6"),
            new PaylineDefinition(8,  new int[]{1, 0, 0, 0, 1}, "#EF4444"),
            new PaylineDefinition(9,  new int[]{1, 2, 2, 2, 1}, "#22C55E"),
            new PaylineDefinition(10, new int[]{1, 0, 1, 0, 1}, "#F97316"),
            new PaylineDefinition(11, new int[]{1, 2, 1, 2, 1}, "#14B8A6"),
            new PaylineDefinition(12, new int[]{0, 1, 0, 1, 0}, "#EAB308"),
            new PaylineDefinition(13, new int[]{2, 1, 2, 1, 2}, "#A855F7"),
            new PaylineDefinition(14, new int[]{0, 1, 1, 1, 0}, "#38BDF8"),
            new PaylineDefinition(15, new int[]{2, 1, 1, 1, 2}, "#FB7185"),
            new PaylineDefinition(16, new int[]{1, 1, 0, 1, 1}, "#34D399"),
            new PaylineDefinition(17, new int[]{1, 1, 2, 1, 1}, "#FBBF24"),
            new PaylineDefinition(18, new int[]{0, 2, 0, 2, 0}, "#C084FC"),
            new PaylineDefinition(19, new int[]{2, 0, 2, 0, 2}, "#2DD4BF"),
            new PaylineDefinition(20, new int[]{0, 2, 2, 2, 0}, "#F43F5E")
    );

    public PaylineDefinition {
        if (lineNumber < 1 || lineNumber > 20) {
            throw new IllegalArgumentException("Payline number must be between 1 and 20");
        }
        if (rows == null || rows.length != GridMatrix.REELS) {
            throw new IllegalArgumentException("Payline must specify exactly " + GridMatrix.REELS + " row indices");
        }
        Objects.requireNonNull(colorHex, "Payline colorHex cannot be null");
        if (colorHex.isBlank()) {
            throw new IllegalArgumentException("Payline colorHex cannot be blank");
        }
        for (int row : rows) {
            if (row < 0 || row >= GridMatrix.ROWS) {
                throw new IllegalArgumentException("Payline row index out of bounds [0, " + (GridMatrix.ROWS - 1) + "]: " + row);
            }
        }
        rows = rows.clone();
    }

    @Override
    public int[] rows() {
        return rows.clone();
    }

    public int rowAt(int reel) {
        return rows[reel];
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PaylineDefinition that)) return false;
        return lineNumber == that.lineNumber
                && Arrays.equals(rows, that.rows)
                && Objects.equals(colorHex, that.colorHex);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(lineNumber, colorHex);
        result = 31 * result + Arrays.hashCode(rows);
        return result;
    }

    @Override
    public String toString() {
        return "PaylineDefinition[lineNumber=" + lineNumber
                + ", rows=" + Arrays.toString(rows)
                + ", colorHex=" + colorHex + "]";
    }
}
