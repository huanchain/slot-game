package com.lostslot.domain;

import com.lostslot.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void enforcesScaleAndRejectsNegativeIncludingSubCentNegative() {
        Money m = Money.of("12.345");
        assertThat(m.amount()).isEqualByComparingTo("12.35");
        assertThat(Money.of("0.004")).isEqualTo(Money.ZERO);

        assertThatThrownBy(() -> Money.of("-0.01"))
                .isInstanceOf(IllegalArgumentException.class);
        // Critical edge case: -0.004 must be rejected BEFORE rounding to 0.00
        assertThatThrownBy(() -> Money.of("-0.004"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.of((BigDecimal) null))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.0001})
    void rejectsNonFiniteAndNegativeDoubles(double invalid) {
        assertThatThrownBy(() -> Money.of(invalid))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void supportsImmutableArithmeticAndComparisons() {
        Money balance = Money.of("100.00");
        Money bet = Money.of("5.00");

        assertThat(balance.add(bet)).isEqualTo(Money.of("105.00"));
        assertThat(balance.subtract(bet)).isEqualTo(Money.of("95.00"));
        assertThat(bet.divideBy(20)).isEqualTo(Money.of("0.25"));
        assertThat(Money.of("0.25").multiply(40)).isEqualTo(Money.of("10.00"));
        assertThat(Money.of("0.25").multiply(0)).isEqualTo(Money.ZERO);
        assertThat(balance.multiply(new BigDecimal("0.006"))).isEqualTo(Money.of("0.60"));
        assertThat(balance).isEqualTo(Money.of("100.00"));

        assertThat(Money.ZERO.isGreaterThanZero()).isFalse();
        assertThat(Money.of("0.01").isGreaterThanZero()).isTrue();
        assertThat(balance.isGreaterThanOrEqual(balance)).isTrue();
        assertThat(bet.isGreaterThanOrEqual(balance)).isFalse();
        assertThat(balance.toString()).isEqualTo("100.00");
    }

    @Test
    void rejectsInvalidArithmeticOperands() {
        Money m = Money.of("2.00");
        assertThatThrownBy(() -> m.subtract(Money.of("5.00")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> m.multiply(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> m.multiply(new BigDecimal("-0.5")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> m.divideBy(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> m.divideBy(-2))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
