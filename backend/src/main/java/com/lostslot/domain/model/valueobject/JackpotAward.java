package com.lostslot.domain.model.valueobject;

import java.util.Objects;

public record JackpotAward(JackpotTier tier, Money amount) {
    public JackpotAward {
        Objects.requireNonNull(tier, "Jackpot tier cannot be null");
        Objects.requireNonNull(amount, "Jackpot amount cannot be null");
    }
}
