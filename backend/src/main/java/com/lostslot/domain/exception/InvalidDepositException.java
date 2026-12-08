package com.lostslot.domain.exception;

public class InvalidDepositException extends DomainException {
    public InvalidDepositException(String message) {
        super("INVALID_DEPOSIT", message);
    }
}
