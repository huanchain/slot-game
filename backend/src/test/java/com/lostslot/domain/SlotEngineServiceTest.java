package com.lostslot.domain;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.model.valueobject.WinTier;
import com.lostslot.domain.model.valueobject.WinningLine;
import com.lostslot.domain.port.RandomSource;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.SlotEngineService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.lostslot.domain.model.valueobject.SymbolType.*;
import static org.assertj.core.api.Assertions.assertThat;

class SlotEngineServiceTest {

    private static final RandomSource NO_JACKPOT_RNG = new RandomSource() {
        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public double nextDouble() {
            return 0.99;
        }
    };

    private SlotEngineService engine(RandomSource rng) {
        return new SlotEngineService(ReelStripConfig.defaultStrips(), rng);
    }

    @Test
    void evaluatesWildSubstitutionPayingHigherOfPureWildOrSubstitutedLine() {
        // Middle row (Payline 1): WILD, WILD, WILD, EXPLORER, JACK
        // Pure 3x WILD = 40x lineBet; Substituted 4x EXPLORER = 120x lineBet -> must pay 4x EXPLORER!
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,    WILD,     QUEEN),
                List.of(KING,   WILD,     JACK),
                List.of(QUEEN,  WILD,     ACE),
                List.of(JACK,   EXPLORER, KING),
                List.of(AMULET, JACK,     CHEST)
        ));

        // Bet = 20.00 -> lineBet = 1.00
        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(20.00), false, 1, new JackpotPool()
        );

        WinningLine line1 = outcome.winningLines().stream()
                .filter(w -> w.paylineNumber() == 1)
                .findFirst()
                .orElseThrow();

        assertThat(line1.matchedSymbol()).isEqualTo(EXPLORER);
        assertThat(line1.matchCount()).isEqualTo(4);
        assertThat(line1.payout()).isEqualTo(Money.of("120.00"));
    }

    @Test
    void paysPureWildWhenHigherThanSubstitutedLowSymbol() {
        // Middle row (Payline 1): WILD, WILD, WILD, JACK, QUEEN
        // Pure 3x WILD = 40x lineBet; Substituted 4x JACK = 16x lineBet -> must pay 3x WILD!
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,   WILD,  QUEEN),
                List.of(KING,  WILD,  AMULET),
                List.of(CHEST, WILD,  ACE),
                List.of(IDOL,  JACK,  KING),
                List.of(AMULET, QUEEN, CHEST)
        ));

        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(20.00), false, 1, new JackpotPool()
        );

        WinningLine line1 = outcome.winningLines().stream()
                .filter(w -> w.paylineNumber() == 1)
                .findFirst()
                .orElseThrow();

        assertThat(line1.matchedSymbol()).isEqualTo(WILD);
        assertThat(line1.matchCount()).isEqualTo(3);
        assertThat(line1.payout()).isEqualTo(Money.of("40.00"));
    }

    @Test
    void awardsScatterPayoutAndFreeSpinsAnywhereOnGrid() {
        GridMatrix grid = new GridMatrix(List.of(
                List.of(SCATTER, ACE,     KING),
                List.of(QUEEN,   JACK,    AMULET),
                List.of(CHEST,   SCATTER, IDOL),
                List.of(KING,    QUEEN,   ACE),
                List.of(JACK,    AMULET,  SCATTER)
        ));

        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(10.00), false, 1, new JackpotPool()
        );

        assertThat(outcome.scatterWin()).isNotNull();
        assertThat(outcome.scatterWin().scatterCount()).isEqualTo(3);
        assertThat(outcome.scatterWin().awardedFreeSpins()).isEqualTo(8);
        assertThat(outcome.scatterWinTotal()).isEqualTo(Money.of("20.00")); // 2x totalBet
    }

    @Test
    void appliesFreeSpinMultiplierAndTriggersJackpotOnFiveWilds() {
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,   WILD, QUEEN),
                List.of(KING,  WILD, JACK),
                List.of(QUEEN, WILD, ACE),
                List.of(JACK,  WILD, KING),
                List.of(IDOL,  WILD, CHEST)
        ));

        JackpotPool pool = new JackpotPool();
        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(20.00), true, 3, pool
        );

        WinningLine line1 = outcome.winningLines().stream()
                .filter(w -> w.paylineNumber() == 1)
                .findFirst()
                .orElseThrow();

        assertThat(line1.matchedSymbol()).isEqualTo(WILD);
        assertThat(line1.matchCount()).isEqualTo(5);
        // 600 * lineBet(1.00) * multiplier(3) = 1800.00
        assertThat(line1.payout()).isEqualTo(Money.of("1800.00"));
        assertThat(outcome.jackpotAward()).isNotNull();
        assertThat(outcome.winTier()).isEqualTo(WinTier.EPIC_WIN);
    }

    @Test
    void monteCarloSimulationProducesHealthyHitRateAndFreeSpinTriggers() {
        java.util.Random rng = new java.util.Random(20261208L);
        SlotEngineService simEngine = new SlotEngineService(ReelStripConfig.defaultStrips(), new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return rng.nextInt(bound);
            }

            @Override
            public double nextDouble() {
                return rng.nextDouble();
            }
        });

        JackpotPool pool = new JackpotPool();
        BetAmount bet = BetAmount.of(5.00);
        int spins = 5_000;
        int winningSpins = 0;
        int freeSpinTriggers = 0;

        for (int i = 0; i < spins; i++) {
            SpinOutcome outcome = simEngine.spin(bet, false, 1, pool);
            if (outcome.isWin()) {
                winningSpins++;
            }
            if (outcome.awardedFreeSpins() > 0) {
                freeSpinTriggers++;
            }
        }

        double hitRate = (double) winningSpins / spins;
        assertThat(hitRate).isBetween(0.10, 0.70);
        assertThat(freeSpinTriggers).isGreaterThan(10);
    }
}
