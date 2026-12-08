package com.lostslot.domain.exception;

public class SessionNotFoundException extends DomainException {
    public SessionNotFoundException(String sessionId) {
        super("SESSION_NOT_FOUND", "Slot session not found: " + sessionId);
    }
}
