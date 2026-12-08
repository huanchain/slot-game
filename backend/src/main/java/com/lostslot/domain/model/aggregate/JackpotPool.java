package com.lostslot.domain.model.aggregate;

import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregate Root managing the four shared progressive Lost Relic Jackpot pools.
 * Tracks sub-cent contributions at scale 4 to avoid rounding inflation on small wagers,
 * truncating cleanly to cents (scale 2) on display and claim.
 */
public class JackpotPool {

    private static final int INTERNAL_SCALE = 4;

    private static final BigDecimal MINI_RATE  = new BigDecimal("0.0060");
    private static final BigDecimal MINOR_RATE = new BigDecimal("0.0050");
    private static final BigDecimal MAJOR_RATE = new BigDecimal("0.0050");
    private static final BigDecimal GRAND_RATE = new BigDecimal("0.0040");

    private final EnumMap<JackpotTier, BigDecimal> exactPools;

    public JackpotPool() {
        this.exactPools = new EnumMap<>(JackpotTier.class);
        for (JackpotTier tier : JackpotTier.values()) {
            this.exactPools.put(tier, toInternal(tier.getSeedAmount()));
        }
    }

    public JackpotPool(Map<JackpotTier, Money> initialPools) {
        Objects.requireNonNull(initialPools, "Initial pools cannot be null");
        this.exactPools = new EnumMap<>(JackpotTier.class);
        for (JackpotTier tier : JackpotTier.values()) {
            Money seed = initialPools.getOrDefault(tier, tier.getSeedAmount());
            this.exactPools.put(tier, toInternal(seed));
        }
    }

    public synchronized void contributeFromWager(Money wager) {
        Objects.requireNonNull(wager, "Wager cannot be null");
        if (!wager.isGreaterThanZero()) {
            return;
        }
        BigDecimal wagerAmount = wager.amount();
        addExact(JackpotTier.MINI,  wagerAmount.multiply(MINI_RATE));
        addExact(JackpotTier.MINOR, wagerAmount.multiply(MINOR_RATE));
        addExact(JackpotTier.MAJOR, wagerAmount.multiply(MAJOR_RATE));
        addExact(JackpotTier.GRAND, wagerAmount.multiply(GRAND_RATE));
    }

    private void addExact(JackpotTier tier, BigDecimal delta) {
        BigDecimal scaledDelta = delta.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP);
        exactPools.put(tier, exactPools.get(tier).add(scaledDelta));
    }

    public synchronized JackpotAward claim(JackpotTier tier) {
        Objects.requireNonNull(tier, "Jackpot tier cannot be null");
        Money wonAmount = toDisplayMoney(exactPools.get(tier));
        exactPools.put(tier, toInternal(tier.getSeedAmount()));
        return new JackpotAward(tier, wonAmount);
    }

    public synchronized Money amountOf(JackpotTier tier) {
        return toDisplayMoney(exactPools.get(tier));
    }

    public synchronized BigDecimal exactAmountOf(JackpotTier tier) {
        return exactPools.get(tier);
    }

    public synchronized Map<JackpotTier, Money> snapshot() {
        EnumMap<JackpotTier, Money> result = new EnumMap<>(JackpotTier.class);
        for (JackpotTier tier : JackpotTier.values()) {
            result.put(tier, toDisplayMoney(exactPools.get(tier)));
        }
        return Map.copyOf(result);
    }

    private static BigDecimal toInternal(Money money) {
        return money.amount().setScale(INTERNAL_SCALE, RoundingMode.UNNECESSARY);
    }

    private static Money toDisplayMoney(BigDecimal exact) {
        return Money.of(exact.setScale(2, RoundingMode.DOWN));
    }
}
