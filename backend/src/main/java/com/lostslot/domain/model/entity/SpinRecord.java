package com.lostslot.domain.model.entity;

import com.lostslot.domain.model.valueobject.JackpotTier;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.SpinId;
import com.lostslot.domain.model.valueobject.SpinOutcome;
import com.lostslot.domain.model.valueobject.WinTier;

import java.time.Instant;

/**
 * Entity recording a single completed spin inside a SlotSession aggregate.
 */
public record SpinRecord(
        SpinId spinId,
        Money wagered,
        Money totalWin,
        WinTier winTier,
        boolean freeSpinUsed,
        int appliedMultiplier,
        int winningLineCount,
        int awardedFreeSpins,
        JackpotTier jackpotTier,
        Money balanceAfter,
        Instant timestamp
) {
    public static SpinRecord fromOutcome(SpinOutcome outcome, Money wagered, Money balanceAfter, Instant timestamp) {
        return new SpinRecord(
                outcome.spinId(),
                wagered,
                outcome.totalWin(),
                outcome.winTier(),
                outcome.freeSpinUsed(),
                outcome.appliedMultiplier(),
                outcome.winningLines().size(),
                outcome.awardedFreeSpins(),
                outcome.jackpotAward() != null ? outcome.jackpotAward().tier() : null,
                balanceAfter,
                timestamp
        );
    }
}
