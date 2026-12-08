package com.lostslot.interfaces.rest;

import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.RtpSpecView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.interfaces.websocket.WebSocketBroadcaster;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(originPatterns = "#{'${lostslot.websocket.allowed-origins:http://localhost:*,http://127.0.0.1:*}'.split(',')}")
public class GameInfoController {

    private final SlotGameApplicationService gameService;
    private final WebSocketBroadcaster broadcaster;

    public GameInfoController(
            SlotGameApplicationService gameService,
            WebSocketBroadcaster broadcaster
    ) {
        this.gameService = gameService;
        this.broadcaster = broadcaster;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        JackpotPoolView jackpots = gameService.getJackpots();
        return Map.of(
                "status", "UP",
                "service", "lost-slot-backend",
                "websocketEndpoint", "/ws/slot",
                "connectedPlayers", broadcaster.connectedCount(),
                "jackpots", jackpots,
                "timestamp", Instant.now()
        );
    }

    @GetMapping("/paytable")
    public PaytableView paytable() {
        return gameService.getPaytable();
    }

    @GetMapping("/rtp")
    public RtpSpecView rtp() {
        return gameService.getRtpSpec();
    }
}
