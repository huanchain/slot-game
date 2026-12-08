package com.lostslot.application.dto;

import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.GridPosition;
import com.lostslot.domain.model.valueobject.JackpotAward;
import com.lostslot.domain.model.valueobject.ScatterWin;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.WinningLine;

import java.math.BigDecimal;
import java.util.List;

public record SpinResultView(
        String spinId,
        List<List<String>> grid,
        List<Integer> reelStops,
        BigDecimal betAmount,
        boolean freeSpinUsed,
        int appliedMultiplier,
        List<WinningLineDto> winningLines,
        ScatterWinDto scatterWin,
        JackpotAwardDto jackpotAward,
        BigDecimal lineWinTotal,
        BigDecimal scatterWinTotal,
        BigDecimal totalWin,
        String winTier,
        int scatterCount,
        SessionStateView session
) {
    public record PositionDto(int reel, int row) {
        public static PositionDto from(GridPosition pos) {
            return new PositionDto(pos.reel(), pos.row());
        }
    }

    public record WinningLineDto(
            int paylineNumber,
            String colorHex,
            String matchedSymbol,
            int matchCount,
            List<PositionDto> positions,
            BigDecimal payout,
            int appliedMultiplier
    ) {
        public static WinningLineDto from(WinningLine line) {
            return new WinningLineDto(
                    line.paylineNumber(),
                    line.colorHex(),
                    line.matchedSymbol().getCode(),
                    line.matchCount(),
                    line.positions().stream().map(PositionDto::from).toList(),
                    line.payout().amount(),
                    line.appliedMultiplier()
            );
        }
    }

    public record ScatterWinDto(
            int scatterCount,
            List<PositionDto> positions,
            BigDecimal payout,
            int awardedFreeSpins
    ) {
        public static ScatterWinDto from(ScatterWin sw) {
            if (sw == null) {
                return null;
            }
            return new ScatterWinDto(
                    sw.scatterCount(),
                    sw.positions().stream().map(PositionDto::from).toList(),
                    sw.payout().amount(),
                    sw.awardedFreeSpins()
            );
        }
    }

    public record JackpotAwardDto(String tier, BigDecimal amount) {
        public static JackpotAwardDto from(JackpotAward award) {
            if (award == null) {
                return null;
            }
            return new JackpotAwardDto(award.tier().name(), award.amount().amount());
        }
    }

    public static SpinResultView from(SpinOutcome outcome, SlotSession.Snapshot snapshot, JackpotPool jackpotPool) {
        return new SpinResultView(
                outcome.spinId().value(),
                SessionStateView.toGridCodes(outcome.grid()),
                outcome.reelStops(),
                outcome.bet().totalBet().amount(),
                outcome.freeSpinUsed(),
                outcome.appliedMultiplier(),
                outcome.winningLines().stream().map(WinningLineDto::from).toList(),
                ScatterWinDto.from(outcome.scatterWin()),
                JackpotAwardDto.from(outcome.jackpotAward()),
                outcome.lineWinTotal().amount(),
                outcome.scatterWinTotal().amount(),
                outcome.totalWin().amount(),
                outcome.winTier().name(),
                outcome.scatterCount(),
                SessionStateView.from(snapshot, jackpotPool)
        );
    }
}
