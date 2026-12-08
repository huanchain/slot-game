package com.lostslot.domain.model.valueobject;

import java.util.Objects;
import java.util.UUID;

public record SessionId(String value) {
    public SessionId {
        Objects.requireNonNull(value, "SessionId cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("SessionId cannot be blank");
        }
    }

    public static SessionId generate() {
        return new SessionId(UUID.randomUUID().toString());
    }
}
