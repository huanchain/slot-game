package com.lostslot.domain;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.WinTier;
import com.lostslot.domain.model.valueobject.WinningLine;
import com.lostslot.domain.port.RandomSource;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.SlotEngineService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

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
        // Payline 1: WILD, WILD, WILD, EXPLORER, JACK
        // Pure 3x WILD = 40x lineBet; Substituted 4x EXPLORER = 120x lineBet -> must pay 4x EXPLORER!
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,    WILD,     QUEEN),
                List.of(KING,   WILD,     JACK),
                List.of(QUEEN,  WILD,     ACE),
                List.of(JACK,   EXPLORER, KING),
                List.of(AMULET, JACK,     CHEST)
        ));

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
        // Payline 1: WILD, WILD, WILD, JACK, QUEEN
        // Pure 3x WILD = 40x lineBet; Substituted 4x JACK = 16x lineBet -> must pay 3x WILD!
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,    WILD,  QUEEN),
                List.of(KING,   WILD,  AMULET),
                List.of(CHEST,  WILD,  ACE),
                List.of(IDOL,   JACK,  KING),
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
    void scatterBlocksWildSubstitutionOnPayline() {
        // Payline 1: WILD, SCATTER, EXPLORER, EXPLORER, EXPLORER -> SCATTER stops left-to-right line match
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,    WILD,     KING),
                List.of(QUEEN,  SCATTER,  JACK),
                List.of(IDOL,   EXPLORER, AMULET),
                List.of(CHEST,  EXPLORER, KING),
                List.of(AMULET, EXPLORER, QUEEN)
        ));

        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(20.00), false, 1, new JackpotPool()
        );

        assertThat(outcome.winningLines()).noneMatch(w -> w.paylineNumber() == 1);
    }

    @Test
    void evaluatesZeroWinGridCleanly() {
        GridMatrix grid = new GridMatrix(List.of(
                List.of(ACE,   KING,  QUEEN),
                List.of(JACK,  IDOL,  CHEST),
                List.of(AMULET, EXPLORER, ACE),
                List.of(KING,  QUEEN, JACK),
                List.of(IDOL,  CHEST, AMULET)
        ));

        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(5.00), false, 1, new JackpotPool()
        );

        assertThat(outcome.isWin()).isFalse();
        assertThat(outcome.winningLines()).isEmpty();
        assertThat(outcome.scatterWin()).isNull();
        assertThat(outcome.jackpotAward()).isNull();
        assertThat(outcome.totalWin()).isEqualTo(Money.ZERO);
        assertThat(outcome.winTier()).isEqualTo(WinTier.NONE);
    }

    @Test
    void evaluatesDiagonalVShapePayline4AndMultiLineStackedWins() {
        // Payline 2 (top row): IDOL x5; Payline 4 (0,1,2,1,0): IDOL x5
        GridMatrix grid = new GridMatrix(List.of(
                List.of(IDOL,   ACE,   KING),
                List.of(IDOL,   IDOL,  QUEEN),
                List.of(IDOL,   JACK,  IDOL),
                List.of(IDOL,   IDOL,  AMULET),
                List.of(IDOL,   CHEST, KING)
        ));

        SpinOutcome outcome = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(20.00), false, 1, new JackpotPool()
        );

        assertThat(outcome.winningLines())
                .extracting(WinningLine::paylineNumber)
                .contains(2, 4);
        assertThat(outcome.lineWinTotal()).isGreaterThanOrEqualTo(Money.of("600.00"));
    }

    @Test
    void awardsScatterPayoutAndFreeSpinsFor3And4And5Scatters() {
        // 3 Scatters -> 2x totalBet + 8 FS
        GridMatrix grid3 = new GridMatrix(List.of(
                List.of(SCATTER, ACE,     KING),
                List.of(QUEEN,   JACK,    AMULET),
                List.of(CHEST,   SCATTER, IDOL),
                List.of(KING,    QUEEN,   ACE),
                List.of(JACK,    AMULET,  SCATTER)
        ));
        SpinOutcome out3 = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid3, List.of(0, 0, 0, 0, 0),
                BetAmount.of(10.00), false, 1, new JackpotPool()
        );
        assertThat(out3.scatterWin().awardedFreeSpins()).isEqualTo(8);
        assertThat(out3.scatterWinTotal()).isEqualTo(Money.of("20.00"));

        // 4 Scatters -> 10x totalBet + 12 FS
        GridMatrix grid4 = new GridMatrix(List.of(
                List.of(SCATTER, ACE,     KING),
                List.of(SCATTER, JACK,    AMULET),
                List.of(CHEST,   SCATTER, IDOL),
                List.of(KING,    QUEEN,   ACE),
                List.of(JACK,    AMULET,  SCATTER)
        ));
        SpinOutcome out4 = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid4, List.of(0, 0, 0, 0, 0),
                BetAmount.of(10.00), false, 1, new JackpotPool()
        );
        assertThat(out4.scatterWin().awardedFreeSpins()).isEqualTo(12);
        assertThat(out4.scatterWinTotal()).isEqualTo(Money.of("100.00"));

        // 5 Scatters -> 50x totalBet + 15 FS
        GridMatrix grid5 = new GridMatrix(List.of(
                List.of(SCATTER, ACE,     KING),
                List.of(SCATTER, JACK,    AMULET),
                List.of(CHEST,   SCATTER, IDOL),
                List.of(SCATTER, QUEEN,   ACE),
                List.of(JACK,    AMULET,  SCATTER)
        ));
        SpinOutcome out5 = engine(NO_JACKPOT_RNG).evaluateGrid(
                SpinId.generate(), grid5, List.of(0, 0, 0, 0, 0),
                BetAmount.of(10.00), false, 1, new JackpotPool()
        );
        assertThat(out5.scatterWin().awardedFreeSpins()).isEqualTo(15);
        assertThat(out5.scatterWinTotal()).isEqualTo(Money.of("500.00"));
        assertThat(out5.winTier()).isEqualTo(WinTier.EPIC_WIN);
    }

    @ParameterizedTest
    @CsvSource({
            "0.10, MINI",
            "0.75, MINOR",
            "0.95, MAJOR",
            "0.99, GRAND"
    })
    void mysteryJackpotAwardsCorrectTierOnPaidSpinAndSkipsOnFreeSpin(double tierRoll, JackpotTier expectedTier) {
        GridMatrix losingGrid = new GridMatrix(List.of(
                List.of(ACE,    KING,     QUEEN),
                List.of(JACK,   IDOL,     CHEST),
                List.of(AMULET, EXPLORER, ACE),
                List.of(KING,   QUEEN,    JACK),
                List.of(IDOL,   CHEST,    AMULET)
        ));

        // First nextDouble() = 0.00001 triggers Mystery Jackpot; second = tierRoll selects tier
        AtomicInteger call = new AtomicInteger(0);
        RandomSource triggerRng = new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }

            @Override
            public double nextDouble() {
                return call.getAndIncrement() == 0 ? 0.00001 : tierRoll;
            }
        };

        JackpotPool pool = new JackpotPool();
        SpinOutcome paid = engine(triggerRng).evaluateGrid(
                SpinId.generate(), losingGrid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(5.00), false, 1, pool
        );
        assertThat(paid.jackpotAward()).isNotNull();
        assertThat(paid.jackpotAward().tier()).isEqualTo(expectedTier);

        // On a free spin without 5 Wilds, Mystery Jackpot does NOT trigger
        call.set(0);
        SpinOutcome free = engine(triggerRng).evaluateGrid(
                SpinId.generate(), losingGrid, List.of(0, 0, 0, 0, 0),
                BetAmount.of(5.00), true, 2, new JackpotPool()
        );
        assertThat(free.jackpotAward()).isNull();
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
        assertThat(line1.payout()).isEqualTo(Money.of("1800.00"));
        assertThat(outcome.jackpotAward()).isNotNull();
        assertThat(outcome.winTier()).isEqualTo(WinTier.EPIC_WIN);
    }

    @Test
    void monteCarloSimulationProducesHealthyHitRateAndFreeSpinTriggers() {
        Random rng = new Random(20261208L);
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
