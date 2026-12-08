package com.lostslot.domain;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class JackpotPoolTest {

    @Test
    void growsOnWagerAndResetsClaimedTierToSeed() {
        JackpotPool pool = new JackpotPool();
        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("50.00"));
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("10000.00"));

        pool.contributeFromWager(Money.of("100.00"));
        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("50.60"));
        assertThat(pool.amountOf(JackpotTier.MINOR)).isEqualTo(Money.of("250.50"));
        assertThat(pool.amountOf(JackpotTier.MAJOR)).isEqualTo(Money.of("1500.50"));
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("10000.40"));

        JackpotAward award = pool.claim(JackpotTier.MINI);
        assertThat(award.tier()).isEqualTo(JackpotTier.MINI);
        assertThat(award.amount()).isEqualTo(Money.of("50.60"));
        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("50.00"));
    }

    @Test
    void accumulatesSubCentContributionsWithoutRoundingInflationOnSmallBets() {
        JackpotPool pool = new JackpotPool();

        // 10 paid spins of $1.00 = $10.00 wagered -> exact 2.0% total contribution = $0.20 across 4 pools
        for (int i = 0; i < 10; i++) {
            pool.contributeFromWager(Money.of("1.00"));
        }

        assertThat(pool.exactAmountOf(JackpotTier.MINI)).isEqualByComparingTo(new BigDecimal("50.0600"));
        assertThat(pool.exactAmountOf(JackpotTier.MINOR)).isEqualByComparingTo(new BigDecimal("250.0500"));
        assertThat(pool.exactAmountOf(JackpotTier.MAJOR)).isEqualByComparingTo(new BigDecimal("1500.0500"));
        assertThat(pool.exactAmountOf(JackpotTier.GRAND)).isEqualByComparingTo(new BigDecimal("10000.0400"));

        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("50.06"));
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("10000.04"));
    }
}
