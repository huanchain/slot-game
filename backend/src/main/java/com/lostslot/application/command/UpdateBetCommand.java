package com.lostslot.application.command;

import java.math.BigDecimal;

public record UpdateBetCommand(String sessionId, BigDecimal betAmount) {
}
