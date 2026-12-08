package com.lostslot.domain.model.valueobject;

import java.util.Objects;
import java.util.UUID;

public record PlayerId(String value) {
    public PlayerId {
        Objects.requireNonNull(value, "PlayerId cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("PlayerId cannot be blank");
        }
    }

    public static PlayerId generate() {
        return new PlayerId("player-" + UUID.randomUUID().toString().substring(0, 8));
    }
}
