package com.lostslot.application.dto;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.JackpotTier;

import java.math.BigDecimal;

public record JackpotPoolView(
        BigDecimal mini,
        BigDecimal minor,
        BigDecimal major,
        BigDecimal grand
) {
    public static JackpotPoolView from(JackpotPool pool) {
        return new JackpotPoolView(
                pool.amountOf(JackpotTier.MINI).amount(),
                pool.amountOf(JackpotTier.MINOR).amount(),
                pool.amountOf(JackpotTier.MAJOR).amount(),
                pool.amountOf(JackpotTier.GRAND).amount()
        );
    }
}
