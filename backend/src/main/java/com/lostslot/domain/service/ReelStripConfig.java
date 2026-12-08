package com.lostslot.domain.service;

import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.SymbolType;

import java.util.ArrayList;
import java.util.List;

import static com.lostslot.domain.model.valueobject.SymbolType.*;

/**
 * Balanced 5-reel virtual strip configuration for Lost Slot.
 * Crafted to deliver lively hit frequency, frequent 2-Scatter teases, and rewarding bonus rounds.
 */
public class ReelStripConfig {

    private final List<List<SymbolType>> reelStrips;

    public ReelStripConfig(List<List<SymbolType>> reelStrips) {
        if (reelStrips == null || reelStrips.size() != GridMatrix.REELS) {
            throw new IllegalArgumentException("ReelStripConfig requires exactly " + GridMatrix.REELS + " reel strips");
        }
        List<List<SymbolType>> copy = new ArrayList<>(GridMatrix.REELS);
        for (int i = 0; i < reelStrips.size(); i++) {
            List<SymbolType> strip = reelStrips.get(i);
            if (strip == null || strip.size() < GridMatrix.ROWS) {
                throw new IllegalArgumentException("Reel strip " + i + " must contain at least " + GridMatrix.ROWS + " symbols");
            }
            copy.add(List.copyOf(strip));
        }
        this.reelStrips = List.copyOf(copy);
    }

    public static ReelStripConfig defaultStrips() {
        List<SymbolType> reel1 = List.of(
                JACK, ACE, IDOL, QUEEN, KING, WILD, JACK, CHEST,
                QUEEN, AMULET, ACE, SCATTER, KING, JACK, EXPLORER,
                QUEEN, AMULET, ACE, JACK, IDOL, KING, QUEEN, CHEST,
                JACK, ACE, KING, AMULET, SCATTER, QUEEN, JACK, EXPLORER,
                KING, IDOL, ACE, QUEEN, WILD
        );

        List<SymbolType> reel2 = List.of(
                QUEEN, KING, AMULET, JACK, ACE, EXPLORER, QUEEN, WILD,
                JACK, IDOL, KING, ACE, CHEST, SCATTER, QUEEN, JACK,
                AMULET, KING, ACE, IDOL, JACK, QUEEN, CHEST, KING,
                WILD, ACE, JACK, EXPLORER, QUEEN, SCATTER, KING, AMULET,
                JACK, ACE, IDOL, QUEEN
        );

        List<SymbolType> reel3 = List.of(
                ACE, JACK, CHEST, KING, QUEEN, WILD, AMULET, JACK,
                EXPLORER, KING, ACE, SCATTER, QUEEN, IDOL, JACK, KING,
                CHEST, ACE, QUEEN, AMULET, WILD, JACK, KING, IDOL,
                ACE, QUEEN, SCATTER, JACK, EXPLORER, KING, AMULET, ACE,
                QUEEN, CHEST, JACK, KING
        );

        List<SymbolType> reel4 = List.of(
                KING, QUEEN, IDOL, ACE, JACK, AMULET, KING, WILD,
                QUEEN, CHEST, JACK, ACE, EXPLORER, SCATTER, KING, QUEEN,
                JACK, IDOL, ACE, AMULET, KING, QUEEN, CHEST, JACK,
                ACE, WILD, KING, QUEEN, SCATTER, JACK, EXPLORER, ACE,
                AMULET, KING, IDOL, QUEEN
        );

        List<SymbolType> reel5 = List.of(
                JACK, QUEEN, EXPLORER, KING, ACE, CHEST, JACK, IDOL,
                QUEEN, WILD, KING, ACE, AMULET, SCATTER, JACK, QUEEN,
                KING, CHEST, ACE, JACK, IDOL, QUEEN, AMULET, KING,
                ACE, JACK, WILD, QUEEN, SCATTER, KING, EXPLORER, JACK,
                ACE, QUEEN, CHEST, KING
        );

        return new ReelStripConfig(List.of(reel1, reel2, reel3, reel4, reel5));
    }

    public List<SymbolType> stripAt(int reelIndex) {
        return reelStrips.get(reelIndex);
    }

    public int stripLength(int reelIndex) {
        return reelStrips.get(reelIndex).size();
    }

    public List<SymbolType> visibleColumn(int reelIndex, int topStopIndex) {
        List<SymbolType> strip = stripAt(reelIndex);
        int len = strip.size();
        int idx0 = Math.floorMod(topStopIndex, len);
        int idx1 = Math.floorMod(topStopIndex + 1, len);
        int idx2 = Math.floorMod(topStopIndex + 2, len);
        return List.of(strip.get(idx0), strip.get(idx1), strip.get(idx2));
    }
}
