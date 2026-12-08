package com.lostslot.domain;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;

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
}
