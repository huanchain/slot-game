package com.lostslot.domain.exception;

import com.lostslot.domain.model.valueobject.Money;

public class InsufficientBalanceException extends DomainException {
    public InsufficientBalanceException(Money currentBalance, Money requiredBet) {
        super("INSUFFICIENT_BALANCE",
                "Insufficient balance (" + currentBalance + ") for bet (" + requiredBet + ")");
    }
}
