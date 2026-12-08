package com.lostslot.domain.exception;

public class InvalidBetException extends DomainException {
    public InvalidBetException(String message) {
        super("INVALID_BET", message);
    }
}
