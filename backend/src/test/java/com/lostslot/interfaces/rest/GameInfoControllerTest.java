package com.lostslot.interfaces.rest;

import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.RtpSpecView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.interfaces.websocket.WebSocketBroadcaster;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameInfoController.class)
class GameInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SlotGameApplicationService gameService;

    @MockitoBean
    private WebSocketBroadcaster broadcaster;

    @Test
    void healthEndpointReturnsStatusConnectedPlayersAndJackpots() throws Exception {
        when(gameService.getJackpots()).thenReturn(new JackpotPoolView(
                new BigDecimal("50.00"),
                new BigDecimal("250.00"),
                new BigDecimal("1500.00"),
                new BigDecimal("10000.00")
        ));
        when(broadcaster.connectedCount()).thenReturn(3);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("lost-slot-backend"))
                .andExpect(jsonPath("$.websocketEndpoint").value("/ws/slot"))
                .andExpect(jsonPath("$.connectedPlayers").value(3))
                .andExpect(jsonPath("$.jackpots.grand").value(10000.00));
    }

    @Test
    void paytableEndpointReturnsAllSymbolsAnd20Paylines() throws Exception {
        when(gameService.getPaytable()).thenReturn(PaytableView.buildDefault());

        mockMvc.perform(get("/api/paytable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reels").value(5))
                .andExpect(jsonPath("$.rows").value(3))
                .andExpect(jsonPath("$.paylineCount").value(20))
                .andExpect(jsonPath("$.symbols.length()").value(10))
                .andExpect(jsonPath("$.paylines.length()").value(20));
    }

    @Test
    void rtpEndpointReturnsCertifiedParSheetSpecification() throws Exception {
        when(gameService.getRtpSpec()).thenReturn(RtpSpecView.fromConfig(ReelStripConfig.defaultStrips()));

        mockMvc.perform(get("/api/rtp"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameTitle").value("Lost Slot"))
                .andExpect(jsonPath("$.certifiedTotalRtpPercent").value(97.19))
                .andExpect(jsonPath("$.paylineCount").value(20))
                .andExpect(jsonPath("$.totalReelCombinations").value(550731776))
                .andExpect(jsonPath("$.reelStripLengths.length()").value(5))
                .andExpect(jsonPath("$.symbolCountsPerReel.length()").value(5));
    }
}
