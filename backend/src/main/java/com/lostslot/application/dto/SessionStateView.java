package com.lostslot.application.dto;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.entity.SpinRecord;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.GridMatrix;
import com.lostslot.domain.model.valueobject.SymbolType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SessionStateView(
        String sessionId,
        String playerId,
        BigDecimal balance,
        BigDecimal currentBet,
        BigDecimal lineBet,
        List<BigDecimal> allowedBets,
        int freeSpinsRemaining,
        int freeSpinMultiplier,
        long totalSpins,
        BigDecimal totalWagered,
        BigDecimal totalWon,
        List<List<String>> currentGrid,
        JackpotPoolView jackpots,
        List<SpinHistoryItemDto> history
) {
    public record SpinHistoryItemDto(
            String spinId,
            BigDecimal wagered,
            BigDecimal totalWin,
            String winTier,
            boolean freeSpinUsed,
            int appliedMultiplier,
            int winningLineCount,
            int awardedFreeSpins,
            String jackpotTier,
            BigDecimal balanceAfter,
            Instant timestamp
    ) {
        public static SpinHistoryItemDto from(SpinRecord r) {
            return new SpinHistoryItemDto(
                    r.spinId().value(),
                    r.wagered().amount(),
                    r.totalWin().amount(),
                    r.winTier().name(),
                    r.freeSpinUsed(),
                    r.appliedMultiplier(),
                    r.winningLineCount(),
                    r.awardedFreeSpins(),
                    r.jackpotTier() != null ? r.jackpotTier().name() : null,
                    r.balanceAfter().amount(),
                    r.timestamp()
            );
        }
    }

    private static final List<List<String>> DEFAULT_INITIAL_GRID = List.of(
            List.of(SymbolType.EXPLORER.getCode(), SymbolType.IDOL.getCode(), SymbolType.ACE.getCode()),
            List.of(SymbolType.CHEST.getCode(), SymbolType.WILD.getCode(), SymbolType.KING.getCode()),
            List.of(SymbolType.SCATTER.getCode(), SymbolType.EXPLORER.getCode(), SymbolType.AMULET.getCode()),
            List.of(SymbolType.QUEEN.getCode(), SymbolType.WILD.getCode(), SymbolType.CHEST.getCode()),
            List.of(SymbolType.IDOL.getCode(), SymbolType.JACK.getCode(), SymbolType.EXPLORER.getCode())
    );

    public static List<List<String>> toGridCodes(GridMatrix grid) {
        return grid.reels().stream()
                .map(col -> col.stream().map(SymbolType::getCode).toList())
                .toList();
    }

    public static SessionStateView from(SlotSession session, JackpotPool jackpotPool) {
        List<List<String>> gridCodes = session.getLastOutcome() != null
                ? toGridCodes(session.getLastOutcome().grid())
                : DEFAULT_INITIAL_GRID;

        List<BigDecimal> allowed = BetAmount.ALLOWED_BETS.stream()
                .map(m -> m.amount())
                .toList();

        List<SpinHistoryItemDto> historyDtos = session.getHistory().stream()
                .map(SpinHistoryItemDto::from)
                .toList();

        return new SessionStateView(
                session.getSessionId().value(),
                session.getPlayerId().value(),
                session.getBalance().amount(),
                session.getCurrentBet().totalBet().amount(),
                session.getCurrentBet().lineBet().amount(),
                allowed,
                session.getFreeSpinsRemaining(),
                session.getFreeSpinMultiplier(),
                session.getTotalSpins(),
                session.getTotalWagered().amount(),
                session.getTotalWon().amount(),
                gridCodes,
                JackpotPoolView.from(jackpotPool),
                historyDtos
        );
    }
}
