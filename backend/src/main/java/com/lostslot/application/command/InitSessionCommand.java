package com.lostslot.application.command;

public record InitSessionCommand(String existingSessionId, String playerName) {
}
