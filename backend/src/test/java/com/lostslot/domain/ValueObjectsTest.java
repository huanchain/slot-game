package com.lostslot.domain;

import com.lostslot.domain.exception.InvalidBetException;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.GridPosition;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PaylineDefinition;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.model.valueobject.WinTier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static com.lostslot.domain.model.valueobject.SymbolType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValueObjectsTest {

    @Test
    void idValueObjectsRejectNullOrBlankAndGenerateUniqueValues() {
        assertThat(PlayerId.generate().value()).startsWith("player-");
        assertThat(SessionId.generate().value()).isNotBlank();
        assertThat(SpinId.generate().value()).startsWith("spin-");
        assertThat(SessionId.generate()).isNotEqualTo(SessionId.generate());

        assertThatThrownBy(() -> new PlayerId("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SessionId("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SpinId(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "1.00,   0.05",
            "2.00,   0.10",
            "5.00,   0.25",
            "10.00,  0.50",
            "20.00,  1.00",
            "50.00,  2.50",
            "100.00, 5.00"
    })
    void allowedBetLevelsDivideIntoExactCentsPerPayline(String totalBet, String expectedLineBet) {
        BetAmount bet = new BetAmount(Money.of(totalBet));
        assertThat(bet.lineBet()).isEqualTo(Money.of(expectedLineBet));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 0.50, 3.00, 15.00, 200.00})
    void rejectsDisallowedBetLevels(double disallowed) {
        assertThatThrownBy(() -> BetAmount.of(disallowed))
                .isInstanceOf(InvalidBetException.class);
    }

    @Test
    void gridPositionEnforces5x3Boundaries() {
        GridPosition valid = new GridPosition(4, 2);
        assertThat(valid.reel()).isEqualTo(4);
        assertThat(valid.row()).isEqualTo(2);

        assertThatThrownBy(() -> new GridPosition(-1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GridPosition(5, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GridPosition(0, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GridPosition(0, 3)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gridMatrixIsDeeplyImmutableAndRejectsInvalidDimensions() {
        List<SymbolType> col0 = new ArrayList<>(List.of(WILD, ACE, KING));
        List<List<SymbolType>> reels = new ArrayList<>(List.of(
                col0,
                List.of(QUEEN, JACK, SCATTER),
                List.of(IDOL, CHEST, AMULET),
                List.of(EXPLORER, WILD, ACE),
                List.of(KING, QUEEN, SCATTER)
        ));

        GridMatrix matrix = new GridMatrix(reels);
        // Mutating original lists must not affect GridMatrix
        col0.set(0, JACK);
        reels.clear();

        assertThat(matrix.at(0, 0)).isEqualTo(WILD);
        assertThat(matrix.findPositionsOf(SCATTER))
                .containsExactly(new GridPosition(1, 2), new GridPosition(4, 2));

        assertThatThrownBy(() -> new GridMatrix(List.of(List.of(ACE, KING, QUEEN))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GridMatrix(List.of(
                List.of(ACE, KING),
                List.of(ACE, KING, QUEEN),
                List.of(ACE, KING, QUEEN),
                List.of(ACE, KING, QUEEN),
                List.of(ACE, KING, QUEEN)
        ))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paylineDefinitionValidatesBoundsProtectsArrayAndSupportsValueEquality() {
        assertThat(PaylineDefinition.ALL_20).hasSize(20);
        int[] src = {0, 1, 2, 1, 0};
        PaylineDefinition p1 = new PaylineDefinition(4, src, "#06B6D4");
        PaylineDefinition p2 = new PaylineDefinition(4, new int[]{0, 1, 2, 1, 0}, "#06B6D4");

        // Defensive clone on construction and accessor
        src[0] = 2;
        int[] exposed = p1.rows();
        exposed[1] = 0;

        assertThat(p1.rowAt(0)).isEqualTo(0);
        assertThat(p1.rowAt(1)).isEqualTo(1);
        assertThat(p1).isEqualTo(p2);
        assertThat(p1.hashCode()).isEqualTo(p2.hashCode());

        assertThatThrownBy(() -> new PaylineDefinition(0, new int[]{0, 0, 0, 0, 0}, "#FFF"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaylineDefinition(21, new int[]{0, 0, 0, 0, 0}, "#FFF"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaylineDefinition(1, new int[]{0, 3, 0, 0, 0}, "#FFF"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaylineDefinition(1, new int[]{0, -1, 0, 0, 0}, "#FFF"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaylineDefinition(1, new int[]{0, 0, 0}, "#FFF"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "0.00,   10.00, NONE",
            "0.01,   10.00, WIN",
            "99.95,  10.00, WIN",      // Critical: 9.995x must NOT round up to BIG_WIN!
            "99.99,  10.00, WIN",
            "100.00, 10.00, BIG_WIN",  // Exact 10x
            "249.99, 10.00, BIG_WIN",
            "250.00, 10.00, MEGA_WIN", // Exact 25x
            "499.99, 10.00, MEGA_WIN",
            "500.00, 10.00, EPIC_WIN", // Exact 50x
            "50.00,   0.00, WIN"       // Zero bet fallback
    })
    void winTierClassifiesExactBoundariesWithoutRoundingInflation(String win, String bet, WinTier expected) {
        assertThat(WinTier.classify(Money.of(win), Money.of(bet))).isEqualTo(expected);
    }

    @Test
    void symbolTypeMultipliersAndPredicatesMatchCatalog() {
        assertThat(WILD.isWild()).isTrue();
        assertThat(WILD.isScatter()).isFalse();
        assertThat(SCATTER.isScatter()).isTrue();
        assertThat(SCATTER.isWild()).isFalse();

        assertThat(EXPLORER.multiplierForCount(0)).isZero();
        assertThat(EXPLORER.multiplierForCount(2)).isZero();
        assertThat(EXPLORER.multiplierForCount(3)).isEqualTo(30);
        assertThat(EXPLORER.multiplierForCount(4)).isEqualTo(120);
        assertThat(EXPLORER.multiplierForCount(5)).isEqualTo(400);
        assertThat(EXPLORER.multiplierForCount(6)).isZero();
    }
}
