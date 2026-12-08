package com.lostslot.application.service;

import com.lostslot.application.command.DepositFundsCommand;
import com.lostslot.application.command.ExecuteSpinCommand;
import com.lostslot.application.command.InitSessionCommand;
import com.lostslot.application.command.UpdateBetCommand;
import com.lostslot.application.dto.JackpotPoolView;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.RtpSpecView;
import com.lostslot.application.dto.SessionStateView;
import com.lostslot.application.dto.SpinResultView;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.exception.SessionNotFoundException;
import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.BetAmount;
import com.lostslot.domain.model.valueobject.Money;
import com.lostslot.domain.model.valueobject.PlayerId;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.port.DomainEventPublisher;
import com.lostslot.domain.port.JackpotPoolRepository;
import com.lostslot.domain.port.SlotSessionRepository;
import com.lostslot.domain.service.SlotEngineService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Application Service coordinating Lost Slot use cases across aggregates, domain services, and ports.
 */
@Service
public class SlotGameApplicationService {

    private final SlotSessionRepository sessionRepository;
    private final JackpotPoolRepository jackpotPoolRepository;
    private final SlotEngineService slotEngineService;
    private final DomainEventPublisher eventPublisher;
    private final Money initialBalance;
    private final BetAmount defaultBet;
    private final int maxHistorySize;

    public SlotGameApplicationService(
            SlotSessionRepository sessionRepository,
            JackpotPoolRepository jackpotPoolRepository,
            SlotEngineService slotEngineService,
            DomainEventPublisher eventPublisher,
            @Value("${lostslot.game.initial-balance:1000.00}") BigDecimal initialBalance,
            @Value("${lostslot.game.default-bet:5.00}") BigDecimal defaultBet,
            @Value("${lostslot.game.max-history-size:30}") int maxHistorySize
    ) {
        this.sessionRepository = sessionRepository;
        this.jackpotPoolRepository = jackpotPoolRepository;
        this.slotEngineService = slotEngineService;
        this.eventPublisher = eventPublisher;
        this.initialBalance = Money.of(initialBalance);
        this.defaultBet = BetAmount.of(defaultBet);
        this.maxHistorySize = maxHistorySize;
    }

    public SessionStateView initOrResumeSession(InitSessionCommand command) {
        JackpotPool jackpotPool = jackpotPoolRepository.load();

        if (command != null && command.existingSessionId() != null && !command.existingSessionId().isBlank()) {
            Optional<SlotSession> existing = sessionRepository.findById(new SessionId(command.existingSessionId()));
            if (existing.isPresent()) {
                return SessionStateView.from(existing.get(), jackpotPool);
            }
        }

        PlayerId playerId = (command != null && command.playerName() != null && !command.playerName().isBlank())
                ? new PlayerId(command.playerName().trim())
                : PlayerId.generate();

        SlotSession session = SlotSession.startNew(playerId, initialBalance, defaultBet, maxHistorySize);
        sessionRepository.save(session);
        eventPublisher.publishAll(session.pullDomainEvents());

        return SessionStateView.from(session, jackpotPool);
    }

    public SpinResultView executeSpin(ExecuteSpinCommand command) {
        SlotSession session = loadSessionOrThrow(command.sessionId());
        JackpotPool jackpotPool = jackpotPoolRepository.load();

        SlotSession.SpinExecution execution = session.playSpin(ctx ->
                slotEngineService.spin(ctx.bet(), ctx.freeSpinUsed(), ctx.activeMultiplier(), jackpotPool)
        );

        sessionRepository.save(session);
        jackpotPoolRepository.save(jackpotPool);
        eventPublisher.publishAll(execution.domainEvents());

        return SpinResultView.from(execution.outcome(), execution.sessionSnapshot(), jackpotPool);
    }

    public SessionStateView updateBet(UpdateBetCommand command) {
        SlotSession session = loadSessionOrThrow(command.sessionId());
        SlotSession.Snapshot snapshot = session.changeBet(BetAmount.of(command.betAmount()));
        sessionRepository.save(session);
        return SessionStateView.from(snapshot, jackpotPoolRepository.load());
    }

    public SessionStateView depositFunds(DepositFundsCommand command) {
        SlotSession session = loadSessionOrThrow(command.sessionId());
        SlotSession.StateChange change = session.deposit(Money.of(command.amount()));
        sessionRepository.save(session);
        eventPublisher.publishAll(change.domainEvents());
        return SessionStateView.from(change.sessionSnapshot(), jackpotPoolRepository.load());
    }

    public SessionStateView getSessionState(String sessionId) {
        SlotSession session = loadSessionOrThrow(sessionId);
        return SessionStateView.from(session, jackpotPoolRepository.load());
    }

    public PaytableView getPaytable() {
        return PaytableView.buildDefault();
    }

    public RtpSpecView getRtpSpec() {
        return RtpSpecView.fromConfig(ReelStripConfig.defaultStrips());
    }

    public JackpotPoolView getJackpots() {
        return JackpotPoolView.from(jackpotPoolRepository.load());
    }

    private SlotSession loadSessionOrThrow(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new SessionNotFoundException("<empty>");
        }
        return sessionRepository.findById(new SessionId(sessionId))
                .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }
}
