package com.lostslot.domain.model.valueobject;

/**
 * Lost Slot symbol catalog with intrinsic payout multipliers (line-bet multipliers for line symbols;
 * total-bet multipliers for SCATTER).
 */
public enum SymbolType {
    WILD("WILD", "Lost Relic Compass", Category.WILD, 40, 160, 600),
    SCATTER("SCATTER", "Ancient Temple Portal", Category.SCATTER, 2, 10, 50),
    EXPLORER("EXPLORER", "Relic Explorer", Category.HIGH, 30, 120, 400),
    IDOL("IDOL", "Lost Golden Idol", Category.HIGH, 25, 90, 300),
    CHEST("CHEST", "Sunken Treasure Chest", Category.HIGH, 20, 70, 220),
    AMULET("AMULET", "Sun Scarab Amulet", Category.HIGH, 15, 50, 160),
    ACE("ACE", "Stone Rune A", Category.LOW, 10, 30, 90),
    KING("KING", "Stone Rune K", Category.LOW, 8, 24, 75),
    QUEEN("QUEEN", "Stone Rune Q", Category.LOW, 6, 20, 60),
    JACK("JACK", "Stone Rune J", Category.LOW, 5, 16, 50);

    public enum Category {
        WILD, SCATTER, HIGH, LOW
    }

    private final String code;
    private final String displayName;
    private final Category category;
    private final int payout3;
    private final int payout4;
    private final int payout5;

    SymbolType(String code, String displayName, Category category, int payout3, int payout4, int payout5) {
        this.code = code;
        this.displayName = displayName;
        this.category = category;
        this.payout3 = payout3;
        this.payout4 = payout4;
        this.payout5 = payout5;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Category getCategory() {
        return category;
    }

    public int getPayout3() {
        return payout3;
    }

    public int getPayout4() {
        return payout4;
    }

    public int getPayout5() {
        return payout5;
    }

    public boolean isWild() {
        return this == WILD;
    }

    public boolean isScatter() {
        return this == SCATTER;
    }

    public int multiplierForCount(int count) {
        return switch (count) {
            case 3 -> payout3;
            case 4 -> payout4;
            case 5 -> payout5;
            default -> 0;
        };
    }
}
