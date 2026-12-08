package com.lostslot.domain.service;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.RtpReport;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.model.valueobject.WinningLine;
import com.lostslot.domain.port.RandomSource;

import java.util.EnumMap;
import java.util.Objects;
import java.util.Random;

/**
 * Pure Domain Service that runs deterministic or stochastic Monte Carlo simulations across
 * complete Paid Spin + Free Spin bonus cycles to compute exact RTP components, hit frequency,
 * symbol contribution breakdown, and volatility (standard deviation of round returns).
 */
public class RtpSimulationService {

    private final ReelStripConfig reelStripConfig;

    public RtpSimulationService(ReelStripConfig reelStripConfig) {
        this.reelStripConfig = Objects.requireNonNull(reelStripConfig, "ReelStripConfig cannot be null");
    }

    public RtpReport simulate(long paidSpins, BetAmount betAmount, long seed) {
        if (paidSpins <= 0) {
            throw new IllegalArgumentException("paidSpins must be positive: " + paidSpins);
        }
        Objects.requireNonNull(betAmount, "BetAmount cannot be null");

        Random rng = new Random(seed);
        RandomSource randomSource = new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return rng.nextInt(bound);
            }

            @Override
            public double nextDouble() {
                return rng.nextDouble();
            }
        };

        SlotEngineService engine = new SlotEngineService(reelStripConfig, randomSource);
        JackpotPool jackpotPool = new JackpotPool();

        double betValue = betAmount.totalBet().amount().doubleValue();
        double totalWagered = paidSpins * betValue;

        double baseLineWon = 0.0;
        double baseScatterWon = 0.0;
        double freeSpinsWon = 0.0;
        double jackpotWon = 0.0;

        long winningRounds = 0;
        long freeSpinTriggers = 0;
        long totalFreeSpinsPlayed = 0;
        long bigWins = 0;
        long megaWins = 0;
        long epicWins = 0;
        long jackpotHits = 0;

        double maxWinMult = 0.0;
        // Welford's online algorithm for numerical stability of variance / SD of round multiples (win / bet)
        double meanMult = 0.0;
        double m2 = 0.0;

        EnumMap<SymbolType, Double> symbolWon = new EnumMap<>(SymbolType.class);
        for (SymbolType type : SymbolType.values()) {
            symbolWon.put(type, 0.0);
        }

        for (long round = 1; round <= paidSpins; round++) {
            SpinOutcome baseOutcome = engine.spin(betAmount, false, 1, jackpotPool);

            double roundWin = baseOutcome.totalWin().amount().doubleValue();
            baseLineWon += baseOutcome.lineWinTotal().amount().doubleValue();
            baseScatterWon += baseOutcome.scatterWinTotal().amount().doubleValue();

            accumulateLineSymbols(baseOutcome, symbolWon);
            if (baseOutcome.scatterWinTotal().isGreaterThanZero()) {
                symbolWon.merge(SymbolType.SCATTER, baseOutcome.scatterWinTotal().amount().doubleValue(), Double::sum);
            }
            if (baseOutcome.jackpotAward() != null) {
                jackpotWon += baseOutcome.jackpotAward().amount().amount().doubleValue();
                jackpotHits++;
            }

            // Play out complete triggered Free Spins bonus round (including retriggers & escalating multiplier)
            int fsRemaining = baseOutcome.awardedFreeSpins();
            if (fsRemaining > 0) {
                freeSpinTriggers++;
                int fsMultiplier = baseOutcome.scatterCount() >= 5 ? 3 : 2;

                while (fsRemaining > 0) {
                    fsRemaining--;
                    totalFreeSpinsPlayed++;

                    SpinOutcome fsOutcome = engine.spin(betAmount, true, fsMultiplier, jackpotPool);
                    double fsTotal = fsOutcome.totalWin().amount().doubleValue();
                    double fsJackpot = fsOutcome.jackpotAward() != null
                            ? fsOutcome.jackpotAward().amount().amount().doubleValue()
                            : 0.0;

                    roundWin += fsTotal;
                    freeSpinsWon += (fsTotal - fsJackpot);
                    if (fsOutcome.jackpotAward() != null) {
                        jackpotWon += fsJackpot;
                        jackpotHits++;
                    }

                    accumulateLineSymbols(fsOutcome, symbolWon);
                    if (fsOutcome.scatterWinTotal().isGreaterThanZero()) {
                        symbolWon.merge(SymbolType.SCATTER, fsOutcome.scatterWinTotal().amount().doubleValue(), Double::sum);
                    }

                    if (fsOutcome.isWin() && fsMultiplier < SlotSession.MAX_FREE_SPIN_MULTIPLIER) {
                        fsMultiplier++;
                    }
                    if (fsOutcome.awardedFreeSpins() > 0) {
                        fsRemaining += fsOutcome.awardedFreeSpins();
                    }
                }
            }

            if (roundWin > 0.0) {
                winningRounds++;
            }

            double roundMult = roundWin / betValue;
            if (roundMult > maxWinMult) {
                maxWinMult = roundMult;
            }
            if (roundMult >= 50.0) {
                epicWins++;
            } else if (roundMult >= 25.0) {
                megaWins++;
            } else if (roundMult >= 10.0) {
                bigWins++;
            }

            double delta = roundMult - meanMult;
            meanMult += delta / round;
            double delta2 = roundMult - meanMult;
            m2 += delta * delta2;
        }

        double totalReturned = baseLineWon + baseScatterWon + freeSpinsWon + jackpotWon;
        double sd = paidSpins > 1 ? Math.sqrt(m2 / (paidSpins - 1)) : 0.0;

        EnumMap<SymbolType, Double> symbolRtp = new EnumMap<>(SymbolType.class);
        for (SymbolType type : SymbolType.values()) {
            symbolRtp.put(type, (symbolWon.get(type) / totalWagered) * 100.0);
        }

        return new RtpReport(
                paidSpins,
                totalFreeSpinsPlayed,
                betAmount,
                totalWagered,
                totalReturned,
                (baseLineWon / totalWagered) * 100.0,
                (baseScatterWon / totalWagered) * 100.0,
                (freeSpinsWon / totalWagered) * 100.0,
                (jackpotWon / totalWagered) * 100.0,
                (totalReturned / totalWagered) * 100.0,
                ((double) winningRounds / paidSpins) * 100.0,
                ((double) freeSpinTriggers / paidSpins) * 100.0,
                sd,
                maxWinMult,
                bigWins,
                megaWins,
                epicWins,
                jackpotHits,
                symbolRtp
        );
    }

    private void accumulateLineSymbols(SpinOutcome outcome, EnumMap<SymbolType, Double> symbolWon) {
        for (WinningLine line : outcome.winningLines()) {
            symbolWon.merge(line.matchedSymbol(), line.payout().amount().doubleValue(), Double::sum);
        }
    }
}
