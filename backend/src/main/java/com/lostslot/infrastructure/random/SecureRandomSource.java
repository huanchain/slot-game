package com.lostslot.infrastructure.random;

import com.lostslot.domain.port.RandomSource;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SecureRandomSource implements RandomSource {

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public int nextInt(int bound) {
        return secureRandom.nextInt(bound);
    }

    @Override
    public double nextDouble() {
        return secureRandom.nextDouble();
    }
}
