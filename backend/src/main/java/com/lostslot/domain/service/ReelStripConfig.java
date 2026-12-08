package com.lostslot.domain.service;

import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.SymbolType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.lostslot.domain.model.valueobject.SymbolType.*;

/**
 * Calibrated 5-reel virtual strip configuration (56 stops per reel) for Lost Slot.
 * Certified ~96.5% Total RTP (Base Game + Free Spins + Progressive Jackpot),
 * lively hit frequency (~49%), and ~1-in-95 Free Spins bonus trigger cadence.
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
                throw new IllegalArgumentException(
                        "Reel strip " + i + " must contain at least " + GridMatrix.ROWS + " symbols");
            }
            copy.add(List.copyOf(strip));
        }
        this.reelStrips = List.copyOf(copy);
    }

    public static ReelStripConfig defaultStrips() {
        // Exact certified count per 56-stop reel (verified by ReelStripConfigTest & RtpVerificationTest):
        // WILD=3, SCATTER=2, EXPLORER=4, IDOL=4, CHEST=4, AMULET=5, ACE=7, KING=8, QUEEN=9, JACK=10
        // Exact certified count per 56-stop reel (verified by ReelStripConfigTest &
        // RtpVerificationTest):
        // WILD=3, SCATTER=2, EXPLORER=4, IDOL=4, CHEST=4, AMULET=5, ACE=7, KING=8,
        // QUEEN=9, JACK=10
        List<SymbolType> reel1 = List.of(
                JACK, QUEEN, KING, ACE, AMULET, EXPLORER, QUEEN, IDOL,
                KING, JACK, WILD, JACK, QUEEN, CHEST, KING, ACE,
                EXPLORER, SCATTER, QUEEN, IDOL, KING, ACE, AMULET, JACK,
                QUEEN, CHEST, KING, ACE, WILD, JACK, QUEEN, JACK,
                ACE, AMULET, JACK, IDOL, QUEEN, KING, JACK, ACE,
                JACK, EXPLORER, QUEEN, KING, SCATTER, ACE, AMULET, JACK,
                CHEST, QUEEN, WILD, KING, EXPLORER, IDOL, CHEST, AMULET
        );

        List<SymbolType> reel2 = List.of(
                QUEEN, KING, ACE, JACK, IDOL, EXPLORER, KING, AMULET,
                ACE, JACK, CHEST, QUEEN, WILD, KING, ACE, EXPLORER,
                IDOL, QUEEN, KING, SCATTER, ACE, JACK, AMULET, QUEEN,
                KING, CHEST, JACK, QUEEN, JACK, JACK, WILD, ACE,
                AMULET, JACK, QUEEN, IDOL, KING, ACE, JACK, QUEEN,
                EXPLORER, QUEEN, KING, JACK, AMULET, JACK, SCATTER, QUEEN,
                CHEST, KING, ACE, WILD, EXPLORER, IDOL, CHEST, AMULET
        );

        List<SymbolType> reel3 = List.of(
                KING, ACE, JACK, QUEEN, CHEST, EXPLORER, ACE, AMULET,
                JACK, QUEEN, IDOL, KING, ACE, WILD, EXPLORER, QUEEN,
                AMULET, KING, CHEST, JACK, QUEEN, SCATTER, CHEST, KING,
                ACE, IDOL, JACK, QUEEN, JACK, KING, ACE, WILD,
                AMULET, QUEEN, KING, ACE, JACK, QUEEN, JACK, IDOL,
                KING, EXPLORER, ACE, JACK, QUEEN, JACK, KING, SCATTER,
                JACK, AMULET, WILD, QUEEN, EXPLORER, IDOL, CHEST, AMULET
        );

        List<SymbolType> reel4 = List.of(
                ACE, JACK, QUEEN, KING, AMULET, EXPLORER, JACK, IDOL,
                QUEEN, KING, CHEST, ACE, JACK, QUEEN, WILD, KING,
                EXPLORER, ACE, IDOL, AMULET, QUEEN, KING, SCATTER, ACE,
                JACK, CHEST, QUEEN, KING, JACK, KING, JACK, QUEEN,
                AMULET, WILD, ACE, JACK, IDOL, QUEEN, KING, JACK,
                ACE, EXPLORER, JACK, QUEEN, CHEST, KING, ACE, AMULET,
                JACK, SCATTER, QUEEN, WILD, EXPLORER, IDOL, CHEST, AMULET
        );

        List<SymbolType> reel5 = List.of(
                JACK, KING, QUEEN, ACE, IDOL, EXPLORER, KING, CHEST,
                QUEEN, ACE, AMULET, JACK, KING, QUEEN, ACE, WILD,
                EXPLORER, IDOL, KING, QUEEN, AMULET, ACE, JACK, SCATTER,
                KING, CHEST, QUEEN, JACK, QUEEN, JACK, JACK, QUEEN,
                ACE, AMULET, WILD, KING, QUEEN, IDOL, ACE, JACK,
                JACK, KING, EXPLORER, JACK, ACE, CHEST, JACK, AMULET,
                KING, QUEEN, SCATTER, WILD, EXPLORER, IDOL, CHEST, AMULET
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

    public List<Map<SymbolType, Integer>> symbolCountsPerReel() {
        List<Map<SymbolType, Integer>> counts = new ArrayList<>(reelStrips.size());
        for (List<SymbolType> strip : reelStrips) {
            EnumMap<SymbolType, Integer> map = new EnumMap<>(SymbolType.class);
            for (SymbolType type : SymbolType.values()) {
                map.put(type, 0);
            }
            for (SymbolType sym : strip) {
                map.merge(sym, 1, Integer::sum);
            }
            counts.add(Map.copyOf(map));
        }
        return List.copyOf(counts);
    }
}
