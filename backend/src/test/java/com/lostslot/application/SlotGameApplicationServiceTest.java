package com.lostslot.application;

import com.lostslot.application.command.DepositFundsCommand;
import com.lostslot.application.command.ExecuteSpinCommand;
import com.lostslot.application.command.InitSessionCommand;
import com.lostslot.application.command.UpdateBetCommand;
import com.lostslot.application.dto.PaytableView;
import com.lostslot.application.dto.SessionStateView;
import com.lostslot.application.dto.SpinResultView;
import com.lostslot.application.service.SlotGameApplicationService;
import com.lostslot.domain.event.DomainEvent;
import com.lostslot.domain.exception.SessionNotFoundException;
import com.lostslot.domain.model.aggregate.JackpotPool;
import com.lostslot.domain.model.aggregate.SlotSession;
import com.lostslot.domain.model.valueobject.SessionId;
import com.lostslot.domain.port.DomainEventPublisher;
import com.lostslot.domain.port.JackpotPoolRepository;
import com.lostslot.domain.port.RandomSource;
import com.lostslot.domain.port.SlotSessionRepository;
import com.lostslot.domain.service.ReelStripConfig;
import com.lostslot.domain.service.SlotEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlotGameApplicationServiceTest {

    private Map<SessionId, SlotSession> sessionStore;
    private JackpotPool jackpotPool;
    private List<DomainEvent> publishedEvents;
    private SlotGameApplicationService service;

    @BeforeEach
    void setUp() {
        sessionStore = new HashMap<>();
        jackpotPool = new JackpotPool();
        publishedEvents = new ArrayList<>();

        SlotSessionRepository sessionRepo = new SlotSessionRepository() {
            @Override
            public Optional<SlotSession> findById(SessionId sessionId) {
                return Optional.ofNullable(sessionStore.get(sessionId));
            }

            @Override
            public void save(SlotSession session) {
                sessionStore.put(session.getSessionId(), session);
            }
        };

        JackpotPoolRepository jackpotRepo = new JackpotPoolRepository() {
            @Override
            public JackpotPool load() {
                return jackpotPool;
            }

            @Override
            public void save(JackpotPool pool) {
                jackpotPool = pool;
            }
        };

        DomainEventPublisher publisher = publishedEvents::addAll;
        SlotEngineService engine = new SlotEngineService(ReelStripConfig.defaultStrips(), new RandomSource() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }

            @Override
            public double nextDouble() {
                return 0.99;
            }
        });

        service = new SlotGameApplicationService(
                sessionRepo,
                jackpotRepo,
                engine,
                publisher,
                new BigDecimal("1000.00"),
                new BigDecimal("5.00"),
                20
        );
    }

    @Test
    void initializesNewSessionResumesExistingAndFallsBackForUnknownSessionId() {
        SessionStateView created = service.initOrResumeSession(new InitSessionCommand(null, "  Lara  "));
        assertThat(created.playerId()).isEqualTo("Lara");
        assertThat(created.balance()).isEqualByComparingTo("1000.00");
        assertThat(created.currentBet()).isEqualByComparingTo("5.00");
        assertThat(publishedEvents).hasSize(1);

        // Resuming existing session does NOT create a new one or emit duplicate SessionCreatedEvent
        SessionStateView resumed = service.initOrResumeSession(new InitSessionCommand(created.sessionId(), "Ignored"));
        assertThat(resumed.sessionId()).isEqualTo(created.sessionId());
        assertThat(resumed.playerId()).isEqualTo("Lara");
        assertThat(publishedEvents).hasSize(1);

        // Unknown existingSessionId seamlessly starts a fresh session
        SessionStateView fallback = service.initOrResumeSession(new InitSessionCommand("non-existent", null));
        assertThat(fallback.sessionId()).isNotEqualTo(created.sessionId());
        assertThat(fallback.playerId()).startsWith("player-");
    }

    @Test
    void coordinatesSpinBetUpdateDepositAndQueriesEndToEnd() {
        SessionStateView session = service.initOrResumeSession(new InitSessionCommand(null, "Explorer"));
        publishedEvents.clear();

        SessionStateView afterBet = service.updateBet(new UpdateBetCommand(session.sessionId(), new BigDecimal("20.00")));
        assertThat(afterBet.currentBet()).isEqualByComparingTo("20.00");
        assertThat(afterBet.lineBet()).isEqualByComparingTo("1.00");

        SessionStateView afterDeposit = service.depositFunds(new DepositFundsCommand(session.sessionId(), new BigDecimal("250.00")));
        assertThat(afterDeposit.balance()).isEqualByComparingTo("1250.00");
        assertThat(publishedEvents).hasSize(1);

        publishedEvents.clear();
        SpinResultView spin = service.executeSpin(new ExecuteSpinCommand(session.sessionId()));
        assertThat(spin.grid()).hasSize(5);
        assertThat(spin.session().totalSpins()).isEqualTo(1L);
        assertThat(publishedEvents).isNotEmpty();

        SessionStateView fetched = service.getSessionState(session.sessionId());
        assertThat(fetched.totalSpins()).isEqualTo(1L);

        PaytableView paytable = service.getPaytable();
        assertThat(paytable.symbols()).hasSize(10);
        assertThat(paytable.paylines()).hasSize(20);
        assertThat(service.getJackpots().grand()).isGreaterThan(new BigDecimal("10000.00"));
    }

    @Test
    void throwsSessionNotFoundForMissingOrBlankSessionId() {
        assertThatThrownBy(() -> service.executeSpin(new ExecuteSpinCommand("")))
                .isInstanceOf(SessionNotFoundException.class);
        assertThatThrownBy(() -> service.executeSpin(new ExecuteSpinCommand(null)))
                .isInstanceOf(SessionNotFoundException.class);
        assertThatThrownBy(() -> service.getSessionState("missing-id"))
                .isInstanceOf(SessionNotFoundException.class);
    }
}
