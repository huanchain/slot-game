package com.lostslot.domain;

import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.service.ReelStripConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.lostslot.domain.model.valueobject.SymbolType.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReelStripConfigTest {

    @Test
    void defaultStripsContainFiveNonEmptyReelsWithAllSymbolTypes() {
        ReelStripConfig config = ReelStripConfig.defaultStrips();
        for (int reel = 0; reel < 5; reel++) {
            assertThat(config.stripLength(reel)).isGreaterThanOrEqualTo(30);
            assertThat(config.stripAt(reel)).contains(WILD, SCATTER, EXPLORER, IDOL, CHEST, AMULET, ACE, KING, QUEEN, JACK);
        }
    }

    @Test
    void visibleColumnWrapsCircularlyAtEndAndNegativeIndices() {
        List<SymbolType> strip = List.of(ACE, KING, QUEEN, JACK);
        ReelStripConfig config = new ReelStripConfig(List.of(strip, strip, strip, strip, strip));

        // Wrap around last element: indices 3, 0, 1
        assertThat(config.visibleColumn(0, 3)).containsExactly(JACK, ACE, KING);
        // Negative stop index handled safely via floorMod: -1 -> 3, 0, 1
        assertThat(config.visibleColumn(0, -1)).containsExactly(JACK, ACE, KING);
    }

    @Test
    void rejectsWrongReelCountOrShortStrips() {
        List<SymbolType> valid = List.of(ACE, KING, QUEEN);
        assertThatThrownBy(() -> new ReelStripConfig(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReelStripConfig(List.of(valid, valid)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReelStripConfig(List.of(List.of(ACE, KING), valid, valid, valid, valid)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
