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
    void defaultStripsContainFiveBalanced56StopReelsWithCertifiedSymbolCounts() {
        ReelStripConfig config = ReelStripConfig.defaultStrips();
        var counts = config.symbolCountsPerReel();
        assertThat(counts).hasSize(5);

        for (int reel = 0; reel < 5; reel++) {
            assertThat(config.stripLength(reel)).isEqualTo(56);
            assertThat(config.stripAt(reel)).contains(WILD, SCATTER, EXPLORER, IDOL, CHEST, AMULET, ACE, KING, QUEEN, JACK);
            assertThat(counts.get(reel).get(WILD)).isEqualTo(3);
            assertThat(counts.get(reel).get(SCATTER)).isEqualTo(2);
            assertThat(counts.get(reel).get(EXPLORER)).isEqualTo(4);
            assertThat(counts.get(reel).get(IDOL)).isEqualTo(4);
            assertThat(counts.get(reel).get(CHEST)).isEqualTo(4);
            assertThat(counts.get(reel).get(AMULET)).isEqualTo(5);
            assertThat(counts.get(reel).get(ACE)).isEqualTo(7);
            assertThat(counts.get(reel).get(KING)).isEqualTo(8);
            assertThat(counts.get(reel).get(QUEEN)).isEqualTo(9);
            assertThat(counts.get(reel).get(JACK)).isEqualTo(10);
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
