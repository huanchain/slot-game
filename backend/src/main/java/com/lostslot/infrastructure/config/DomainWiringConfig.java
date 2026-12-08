package com.lostslot.infrastructure.config;

import com.lostslot.domain.port.RandomSource;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.RtpSimulationService;
import com.lostslot.domain.service.SlotEngineService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires pure domain services into Spring DI without polluting domain classes with framework annotations.
 */
@Configuration
public class DomainWiringConfig {

    @Bean
    public ReelStripConfig reelStripConfig() {
        return ReelStripConfig.defaultStrips();
    }

    @Bean
    public SlotEngineService slotEngineService(ReelStripConfig reelStripConfig, RandomSource randomSource) {
        return new SlotEngineService(reelStripConfig, randomSource);
    }

    @Bean
    public RtpSimulationService rtpSimulationService(ReelStripConfig reelStripConfig) {
        return new RtpSimulationService(reelStripConfig);
    }
}
