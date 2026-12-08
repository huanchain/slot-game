package com.lostslot.domain;

import com.lostslot.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void enforcesScaleAndNonNegativeInvariants() {
        Money m = Money.of("12.345");
        assertThat(m.amount()).isEqualByComparingTo("12.35");

        assertThatThrownBy(() -> Money.of("-0.01"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void supportsImmutableArithmetic() {
        Money balance = Money.of("100.00");
        Money bet = Money.of("5.00");

        assertThat(balance.subtract(bet)).isEqualTo(Money.of("95.00"));
        assertThat(bet.divideBy(20)).isEqualTo(Money.of("0.25"));
        assertThat(Money.of("0.25").multiply(40)).isEqualTo(Money.of("10.00"));
        assertThat(balance.multiply(new BigDecimal("0.006"))).isEqualTo(Money.of("0.60"));
        assertThat(balance).isEqualTo(Money.of("100.00"));
    }

    @Test
    void rejectsSubtractionBelowZero() {
        assertThatThrownBy(() -> Money.of("2.00").subtract(Money.of("5.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
