package com.lostslot.domain.model.aggregate;

import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Aggregate Root managing the four shared progressive Lost Relic Jackpot pools.
 */
public class JackpotPool {

    private static final BigDecimal MINI_RATE  = new BigDecimal("0.006");
    private static final BigDecimal MINOR_RATE = new BigDecimal("0.005");
    private static final BigDecimal MAJOR_RATE = new BigDecimal("0.005");
    private static final BigDecimal GRAND_RATE = new BigDecimal("0.004");

    private final EnumMap<JackpotTier, Money> pools;

    public JackpotPool() {
        this.pools = new EnumMap<>(JackpotTier.class);
        for (JackpotTier tier : JackpotTier.values()) {
            this.pools.put(tier, tier.getSeedAmount());
        }
    }

    public JackpotPool(Map<JackpotTier, Money> initialPools) {
        Objects.requireNonNull(initialPools, "Initial pools cannot be null");
        this.pools = new EnumMap<>(JackpotTier.class);
        for (JackpotTier tier : JackpotTier.values()) {
            this.pools.put(tier, initialPools.getOrDefault(tier, tier.getSeedAmount()));
        }
    }

    public synchronized void contributeFromWager(Money wager) {
        Objects.requireNonNull(wager, "Wager cannot be null");
        if (!wager.isGreaterThanZero()) {
            return;
        }
        addContribution(JackpotTier.MINI,  wager.multiply(MINI_RATE));
        addContribution(JackpotTier.MINOR, wager.multiply(MINOR_RATE));
        addContribution(JackpotTier.MAJOR, wager.multiply(MAJOR_RATE));
        addContribution(JackpotTier.GRAND, wager.multiply(GRAND_RATE));
    }

    private void addContribution(JackpotTier tier, Money delta) {
        Money effectiveDelta = delta.isGreaterThanZero() ? delta : Money.of("0.01");
        pools.put(tier, pools.get(tier).add(effectiveDelta));
    }

    public synchronized JackpotAward claim(JackpotTier tier) {
        Objects.requireNonNull(tier, "Jackpot tier cannot be null");
        Money wonAmount = pools.get(tier);
        pools.put(tier, tier.getSeedAmount());
        return new JackpotAward(tier, wonAmount);
    }

    public synchronized Money amountOf(JackpotTier tier) {
        return pools.get(tier);
    }

    public synchronized Map<JackpotTier, Money> snapshot() {
        return Map.copyOf(pools);
    }
}
