package com.lostslot.domain.model.valueobject;

import java.util.Objects;
import java.util.UUID;

public record SpinId(String value) {
    public SpinId {
        Objects.requireNonNull(value, "SpinId cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("SpinId cannot be blank");
        }
    }

    public static SpinId generate() {
        return new SpinId("spin-" + UUID.randomUUID().toString().substring(0, 12));
    }
}
