package com.lostslot.domain;

import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.RtpReport;
import com.lostslot.domain.model.valueobject.SymbolType;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.RtpSimulationService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RtpVerificationTest {

    @Test
    void validatesSimulationInputInvariants() {
        RtpSimulationService sim = new RtpSimulationService(ReelStripConfig.defaultStrips());
        assertThatThrownBy(() -> sim.simulate(0, BetAmount.defaultBet(), 1L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> sim.simulate(10, null, 1L))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void producesDeterministicReportsForIdenticalSeed() {
        RtpSimulationService sim = new RtpSimulationService(ReelStripConfig.defaultStrips());
        RtpReport a = sim.simulate(2_000L, BetAmount.of(5.00), 999L);
        RtpReport b = sim.simulate(2_000L, BetAmount.of(5.00), 999L);

        assertThat(a).isEqualTo(b);
        assertThat(a.confidenceInterval95Percent()).isGreaterThan(0.0);
    }

    @Test
    void verifiesCertifiedRtpProfileWithinExpectedCasinoBounds() {
        RtpSimulationService sim = new RtpSimulationService(ReelStripConfig.defaultStrips());
        RtpReport report = sim.simulate(200_000L, BetAmount.of(5.00), 20261208L);

        assertThat(report.totalRtpPercent()).isBetween(93.0, 99.5);
        assertThat(report.baseLineRtpPercent()).isBetween(64.0, 72.0);
        assertThat(report.baseScatterRtpPercent()).isBetween(2.0, 3.5);
        assertThat(report.freeSpinsRtpPercent()).isBetween(20.0, 28.0);
        assertThat(report.jackpotRtpPercent()).isBetween(1.0, 5.5);
        assertThat(report.freeSpinTriggerRatePercent()).isBetween(0.85, 1.25);
        assertThat(report.hitFrequencyPercent()).isBetween(44.0, 54.0);
        assertThat(report.standardDeviation()).isGreaterThan(4.0);

        // Every symbol in the catalog contributes positive return
        for (SymbolType sym : SymbolType.values()) {
            assertThat(report.symbolRtpPercent().get(sym)).isGreaterThan(0.0);
        }
    }

    @Test
    void maintainsConsistentRtpAcrossLowAndHighBetTiers() {
        RtpSimulationService sim = new RtpSimulationService(ReelStripConfig.defaultStrips());
        RtpReport lowBet = sim.simulate(50_000L, BetAmount.of(1.00), 7777L);
        RtpReport highBet = sim.simulate(50_000L, BetAmount.of(50.00), 7777L);

        // Both bet tiers produce consistent Base Line, Base Scatter, and Free Spins RTP within sampling variance
        assertThat(lowBet.baseLineRtpPercent()).isCloseTo(highBet.baseLineRtpPercent(), org.assertj.core.data.Offset.offset(2.0));
        assertThat(lowBet.baseScatterRtpPercent()).isCloseTo(highBet.baseScatterRtpPercent(), org.assertj.core.data.Offset.offset(0.5));
        assertThat(lowBet.freeSpinsRtpPercent()).isCloseTo(highBet.freeSpinsRtpPercent(), org.assertj.core.data.Offset.offset(2.5));
    }
}
