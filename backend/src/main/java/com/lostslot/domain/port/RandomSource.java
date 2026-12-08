package com.lostslot.domain.port;

/**
 * Pure domain abstraction for random number generation (enables deterministic testing).
 */
public interface RandomSource {

    /**
     * Returns a uniformly distributed integer in [0, bound).
     */
    int nextInt(int bound);

    /**
     * Returns a uniformly distributed double in [0.0, 1.0).
     */
    double nextDouble();
}
