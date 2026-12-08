package com.lostslot.domain.service;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.GridPosition;
import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PaylineDefinition;
import com.lostslot.domain.model.valueobject.ScatterWin;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.model.valueobject.WinTier;
import com.lostslot.domain.model.valueobject.WinningLine;
import com.lostslot.domain.port.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure Domain Service responsible for reel spin generation, 20-payline evaluation with Wild substitution,
 * Scatter Free Spins evaluation, and Mystery Relic Jackpot triggers.
 */
public class SlotEngineService {

    private final ReelStripConfig reelStripConfig;
    private final RandomSource randomSource;

    public SlotEngineService(ReelStripConfig reelStripConfig, RandomSource randomSource) {
        this.reelStripConfig = Objects.requireNonNull(reelStripConfig, "ReelStripConfig cannot be null");
        this.randomSource = Objects.requireNonNull(randomSource, "RandomSource cannot be null");
    }

    public SpinOutcome spin(BetAmount bet, boolean freeSpinUsed, int activeMultiplier, JackpotPool jackpotPool) {
        Objects.requireNonNull(bet, "Bet cannot be null");
        Objects.requireNonNull(jackpotPool, "JackpotPool cannot be null");

        List<Integer> stops = new ArrayList<>(GridMatrix.REELS);
        List<List<SymbolType>> columns = new ArrayList<>(GridMatrix.REELS);
        for (int reel = 0; reel < GridMatrix.REELS; reel++) {
            int stopIndex = randomSource.nextInt(reelStripConfig.stripLength(reel));
            stops.add(stopIndex);
            columns.add(reelStripConfig.visibleColumn(reel, stopIndex));
        }

        GridMatrix grid = new GridMatrix(columns);
        if (!freeSpinUsed) {
            jackpotPool.contributeFromWager(bet.totalBet());
        }
        return evaluateGrid(SpinId.generate(), grid, stops, bet, freeSpinUsed, activeMultiplier, jackpotPool);
    }

    public SpinOutcome evaluateGrid(
            SpinId spinId,
            GridMatrix grid,
            List<Integer> reelStops,
            BetAmount bet,
            boolean freeSpinUsed,
            int activeMultiplier,
            JackpotPool jackpotPool
    ) {
        int effectiveMultiplier = Math.max(1, activeMultiplier);
        Money lineBet = bet.lineBet();

        List<WinningLine> winningLines = new ArrayList<>();
        Money lineWinTotal = Money.ZERO;
        boolean hasFiveWildLine = false;

        for (PaylineDefinition payline : PaylineDefinition.ALL_20) {
            WinningLine win = evaluatePayline(grid, payline, lineBet, effectiveMultiplier);
            if (win != null) {
                winningLines.add(win);
                lineWinTotal = lineWinTotal.add(win.payout());
                if (win.matchedSymbol() == SymbolType.WILD && win.matchCount() == 5) {
                    hasFiveWildLine = true;
                }
            }
        }

        List<GridPosition> scatterPositions = grid.findPositionsOf(SymbolType.SCATTER);
        int scatterCount = scatterPositions.size();
        ScatterWin scatterWin = evaluateScatter(scatterPositions, bet.totalBet());
        Money scatterWinTotal = scatterWin != null ? scatterWin.payout() : Money.ZERO;

        JackpotAward jackpotAward = evaluateJackpot(bet, freeSpinUsed, hasFiveWildLine, jackpotPool);
        Money jackpotWinTotal = jackpotAward != null ? jackpotAward.amount() : Money.ZERO;

        Money totalWin = lineWinTotal.add(scatterWinTotal).add(jackpotWinTotal);
        WinTier winTier = WinTier.classify(totalWin, bet.totalBet());

        return new SpinOutcome(
                spinId,
                grid,
                reelStops,
                bet,
                freeSpinUsed,
                effectiveMultiplier,
                winningLines,
                scatterWin,
                jackpotAward,
                lineWinTotal,
                scatterWinTotal,
                totalWin,
                winTier,
                scatterCount
        );
    }

    private WinningLine evaluatePayline(GridMatrix grid, PaylineDefinition payline, Money lineBet, int multiplier) {
        SymbolType[] lineSymbols = new SymbolType[GridMatrix.REELS];
        for (int reel = 0; reel < GridMatrix.REELS; reel++) {
            lineSymbols[reel] = grid.at(reel, payline.rowAt(reel));
        }

        // 1. Evaluate pure-WILD run from reel 0
        int pureWildCount = 0;
        for (int reel = 0; reel < GridMatrix.REELS; reel++) {
            if (lineSymbols[reel].isWild()) {
                pureWildCount++;
            } else {
                break;
            }
        }
        int pureWildMult = SymbolType.WILD.multiplierForCount(pureWildCount);

        // 2. Evaluate substituted target-symbol run from reel 0
        SymbolType targetSymbol = null;
        for (int reel = 0; reel < GridMatrix.REELS; reel++) {
            SymbolType sym = lineSymbols[reel];
            if (sym.isScatter()) {
                break;
            }
            if (!sym.isWild()) {
                targetSymbol = sym;
                break;
            }
        }

        int targetCount = 0;
        int targetMult = 0;
        if (targetSymbol != null) {
            for (int reel = 0; reel < GridMatrix.REELS; reel++) {
                SymbolType sym = lineSymbols[reel];
                if (sym == targetSymbol || sym.isWild()) {
                    targetCount++;
                } else {
                    break;
                }
            }
            targetMult = targetSymbol.multiplierForCount(targetCount);
        }

        // Casino rule: pay whichever evaluation yields the higher payout
        SymbolType winningSymbol;
        int winningCount;
        int baseMult;

        if (pureWildMult >= targetMult && pureWildMult > 0) {
            winningSymbol = SymbolType.WILD;
            winningCount = pureWildCount;
            baseMult = pureWildMult;
        } else if (targetMult > 0) {
            winningSymbol = targetSymbol;
            winningCount = targetCount;
            baseMult = targetMult;
        } else {
            return null;
        }

        Money payout = lineBet.multiply(baseMult).multiply(multiplier);
        List<GridPosition> positions = new ArrayList<>(winningCount);
        for (int reel = 0; reel < winningCount; reel++) {
            positions.add(new GridPosition(reel, payline.rowAt(reel)));
        }

        return new WinningLine(
                payline.lineNumber(),
                payline.colorHex(),
                winningSymbol,
                winningCount,
                positions,
                payout,
                multiplier
        );
    }

    private ScatterWin evaluateScatter(List<GridPosition> scatterPositions, Money totalBet) {
        int count = scatterPositions.size();
        if (count < 3) {
            return null;
        }
        int effectiveCount = Math.min(count, 5);
        int scatterMult = SymbolType.SCATTER.multiplierForCount(effectiveCount);
        Money payout = totalBet.multiply(scatterMult);
        int awardedFreeSpins = switch (effectiveCount) {
            case 3 -> 8;
            case 4 -> 12;
            default -> 15;
        };
        return new ScatterWin(count, scatterPositions, payout, awardedFreeSpins);
    }

    private JackpotAward evaluateJackpot(
            BetAmount bet,
            boolean freeSpinUsed,
            boolean hasFiveWildLine,
            JackpotPool jackpotPool
    ) {
        if (hasFiveWildLine) {
            double tierRoll = randomSource.nextDouble();
            JackpotTier tier = tierRoll < 0.15 ? JackpotTier.GRAND
                    : tierRoll < 0.45 ? JackpotTier.MAJOR
                    : JackpotTier.MINOR;
            return jackpotPool.claim(tier);
        }

        if (freeSpinUsed) {
            return null;
        }

        // Mystery Relic Jackpot trigger scales strictly linearly with wager size so Jackpot RTP (~2.6%)
        // is fair and invariant across all bet levels ($1 to $100).
        double betDollars = bet.totalBet().amount().doubleValue();
        double triggerChance = Math.min(0.05, betDollars * 0.000016);
        double roll = randomSource.nextDouble();
        if (roll >= triggerChance) {
            return null;
        }

        double tierRoll = randomSource.nextDouble();
        JackpotTier tier;
        if (tierRoll < 0.65) {
            tier = JackpotTier.MINI;
        } else if (tierRoll < 0.90) {
            tier = JackpotTier.MINOR;
        } else if (tierRoll < 0.985) {
            tier = JackpotTier.MAJOR;
        } else {
            tier = JackpotTier.GRAND;
        }
        return jackpotPool.claim(tier);
    }
}
