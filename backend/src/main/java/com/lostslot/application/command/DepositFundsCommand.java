package com.lostslot.application.command;

import java.math.BigDecimal;

public record DepositFundsCommand(String sessionId, BigDecimal amount) {
}
