package com.lostslot.domain;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class JackpotPoolTest {

    @Test
    void growsOnWagerAndResetsOnlyClaimedTierToSeed() {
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
        // Unclaimed tiers must stay intact
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("10000.40"));
    }

    @Test
    void ignoresZeroWagerAndSupportsCustomInitialPools() {
        JackpotPool pool = new JackpotPool(Map.of(JackpotTier.GRAND, Money.of("25000.00")));
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("25000.00"));
        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("50.00"));

        pool.contributeFromWager(Money.ZERO);
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("25000.00"));
        assertThat(pool.snapshot()).containsEntry(JackpotTier.GRAND, Money.of("25000.00"));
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

    @Test
    void remainsConsistentUnderConcurrentContributions() throws Exception {
        JackpotPool pool = new JackpotPool();
        int threads = 8;
        int contributionsPerThread = 25; // 200 * $5.00 = $1,000 total wagered

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> {
                    for (int i = 0; i < contributionsPerThread; i++) {
                        pool.contributeFromWager(Money.of("5.00"));
                    }
                    return null;
                });
            }
            for (Future<Void> f : executor.invokeAll(tasks)) {
                f.get();
            }
        } finally {
            executor.shutdownNow();
        }

        // $1,000 * 0.6% = $6.00 MINI, 0.5% = $5.00 MINOR/MAJOR, 0.4% = $4.00 GRAND
        assertThat(pool.amountOf(JackpotTier.MINI)).isEqualTo(Money.of("56.00"));
        assertThat(pool.amountOf(JackpotTier.MINOR)).isEqualTo(Money.of("255.00"));
        assertThat(pool.amountOf(JackpotTier.MAJOR)).isEqualTo(Money.of("1505.00"));
        assertThat(pool.amountOf(JackpotTier.GRAND)).isEqualTo(Money.of("10004.00"));
    }
}
