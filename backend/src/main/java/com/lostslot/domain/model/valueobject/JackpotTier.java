package com.lostslot.domain.model.valueobject;

public enum JackpotTier {
    MINI(Money.of("50.00")),
    MINOR(Money.of("250.00")),
    MAJOR(Money.of("1500.00")),
    GRAND(Money.of("10000.00"));

    private final Money seedAmount;

    JackpotTier(Money seedAmount) {
        this.seedAmount = seedAmount;
    }

    public Money getSeedAmount() {
        return seedAmount;
    }
}
