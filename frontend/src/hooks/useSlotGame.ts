import { useCallback, useEffect, useRef, useState } from 'react';
import type { CelebrationState } from '../components/CelebrationOverlay';
import { SlotWebSocketClient } from '../services/slotWebSocket';
import { soundEngine } from '../services/soundEngine';
import {
  DEFAULT_GRID,
  type BigWinBroadcast,
  type ConnectionStatus,
  type JackpotPool,
  type PaytableData,
  type RtpSpecData,
  type SessionState,
  type SpinResult,
  type SymbolCode,
  type WsEnvelope,
  type WsErrorPayload,
} from '../types/slot';

const SESSION_STORAGE_KEY = 'lost_slot_session_id';

const DEFAULT_JACKPOTS: JackpotPool = {
  mini: 50,
  minor: 250,
  major: 1500,
  grand: 10000,
};

function safeReadSessionId(): string | null {
  try {
    return typeof localStorage !== 'undefined' ? localStorage.getItem(SESSION_STORAGE_KEY) : null;
  } catch {
    return null;
  }
}

function safeSaveSessionId(sessionId: string): void {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(SESSION_STORAGE_KEY, sessionId);
    }
  } catch {
    // Ignore storage failures in restricted private browsing / embedded webviews
  }
}

/**
 * Computes remaining scheduled auto-spins after starting autoplay.
 * When a spin starts immediately, it counts as the first spin so choosing N executes exactly N spins.
 */
export function computeInitialAutoSpinsRemaining(requestedCount: number, launchedImmediately: boolean): number | null {
  if (requestedCount === -1) {
    return -1;
  }
  if (requestedCount <= 0) {
    return null;
  }
  if (!launchedImmediately) {
    return requestedCount;
  }
  return requestedCount > 1 ? requestedCount - 1 : null;
}

/**
 * Computes which reels should ignite with Scatter Anticipation glow before stopping:
 * if 2 or more Scatters have already landed on earlier reels, remaining reels get anticipation.
 */
export function computeScatterAnticipationReels(grid: SymbolCode[][]): boolean[] {
  const result = [false, false, false, false, false];
  let scattersSoFar = 0;
  for (let reel = 0; reel < grid.length; reel++) {
    if (scattersSoFar >= 2) {
      result[reel] = true;
    }
    if (grid[reel].includes('SCATTER')) {
      scattersSoFar++;
    }
  }
  return result;
}

export function useSlotGame() {
  const [connectionStatus, setConnectionStatus] = useState<ConnectionStatus>('connecting');
  const [latencyMs, setLatencyMs] = useState<number | null>(null);
  const [session, setSession] = useState<SessionState | null>(null);
  const [jackpots, setJackpots] = useState<JackpotPool>(DEFAULT_JACKPOTS);
  const [paytable, setPaytable] = useState<PaytableData | null>(null);
  const [rtpSpec, setRtpSpec] = useState<RtpSpecData | null>(null);
  const [ticker, setTicker] = useState<BigWinBroadcast | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  // Reel choreography state
  const [grid, setGrid] = useState<SymbolCode[][]>(DEFAULT_GRID);
  const [reelSpinning, setReelSpinning] = useState<boolean[]>([false, false, false, false, false]);
  const [reelJustStopped, setReelJustStopped] = useState<boolean[]>([false, false, false, false, false]);
  const [anticipationReels, setAnticipationReels] = useState<boolean[]>([false, false, false, false, false]);
  const [isSpinning, setIsSpinning] = useState(false);

  // Win display state
  const [lastSpinResult, setLastSpinResult] = useState<SpinResult | null>(null);
  const [showWins, setShowWins] = useState(false);
  const [activeLineIndex, setActiveLineIndex] = useState<number | null>(null);
  const [displayedBalance, setDisplayedBalance] = useState<number>(1000);
  const [displayedWin, setDisplayedWin] = useState<number>(0);
  const [celebration, setCelebration] = useState<CelebrationState | null>(null);

  // Controls
  const [turbo, setTurbo] = useState(false);
  const [muted, setMuted] = useState(false);
  const [autoSpinsLeft, setAutoSpinsLeft] = useState<number | null>(null);

  const clientRef = useRef<SlotWebSocketClient | null>(null);
  const timersRef = useRef<number[]>([]);
  const errorTimerRef = useRef<number | null>(null);
  const pendingResultRef = useRef<SpinResult | null>(null);
  const turboRef = useRef(turbo);
  const sessionRef = useRef(session);
  const isSpinningRef = useRef(isSpinning);

  turboRef.current = turbo;
  sessionRef.current = session;
  isSpinningRef.current = isSpinning;

  const clearChoreographyTimers = useCallback(() => {
    timersRef.current.forEach((id) => window.clearTimeout(id));
    timersRef.current = [];
  }, []);

  const resetStalledSpinState = useCallback(() => {
    clearChoreographyTimers();
    pendingResultRef.current = null;
    isSpinningRef.current = false;
    setIsSpinning(false);
    setReelSpinning([false, false, false, false, false]);
    setAnticipationReels([false, false, false, false, false]);
    setReelJustStopped([false, false, false, false, false]);
  }, [clearChoreographyTimers]);

  const pushError = useCallback((msg: string) => {
    if (errorTimerRef.current !== null) {
      window.clearTimeout(errorTimerRef.current);
    }
    setErrorMessage(msg);
    errorTimerRef.current = window.setTimeout(() => {
      setErrorMessage(null);
      errorTimerRef.current = null;
    }, 4000);
  }, []);

  const dismissCelebration = useCallback(() => {
    setCelebration(null);
  }, []);

  const finalizeSpinPresentation = useCallback(
    (result: SpinResult) => {
      clearChoreographyTimers();
      pendingResultRef.current = null;
      isSpinningRef.current = false;

      setGrid(result.grid);
      setReelSpinning([false, false, false, false, false]);
      setAnticipationReels([false, false, false, false, false]);
      setIsSpinning(false);

      setSession(result.session);
      setJackpots(result.session.jackpots);
      setDisplayedBalance(result.session.balance);
      setDisplayedWin(result.totalWin);
      setLastSpinResult(result);
      setShowWins(result.totalWin > 0 || Boolean(result.scatterWin));
      setActiveLineIndex(null);

      if (result.jackpotAward) {
        soundEngine.playWin('EPIC_WIN');
        setCelebration({
          kind: 'JACKPOT',
          jackpot: result.jackpotAward,
          amount: result.totalWin,
        });
      } else if (result.scatterWin && result.scatterWin.awardedFreeSpins > 0) {
        soundEngine.playFreeSpins();
        setCelebration({
          kind: 'FREE_SPINS',
          awardedFreeSpins: result.scatterWin.awardedFreeSpins,
          amount: result.totalWin,
        });
      } else if (
        result.winTier === 'BIG_WIN' ||
        result.winTier === 'MEGA_WIN' ||
        result.winTier === 'EPIC_WIN'
      ) {
        soundEngine.playWin(result.winTier);
        setCelebration({
          kind: 'WIN_TIER',
          tier: result.winTier,
          amount: result.totalWin,
        });
      } else if (result.totalWin > 0) {
        soundEngine.playWin('WIN');
      }
    },
    [clearChoreographyTimers]
  );

  const choreographSpinLanding = useCallback(
    (result: SpinResult) => {
      clearChoreographyTimers();
      pendingResultRef.current = result;

      const isTurbo = turboRef.current;
      const anticipationPlan = isTurbo
        ? [false, false, false, false, false]
        : computeScatterAnticipationReels(result.grid);

      let elapsed = isTurbo ? 180 : 420;

      for (let reel = 0; reel < 5; reel++) {
        const hasAnticipation = anticipationPlan[reel];

        if (hasAnticipation) {
          const antDelay = Math.max(0, elapsed - 120);
          const antTimer = window.setTimeout(() => {
            setAnticipationReels((prev) => prev.map((v, i) => (i === reel ? true : v)));
            soundEngine.playAnticipation();
          }, antDelay);
          timersRef.current.push(antTimer);
          elapsed += 480;
        }

        const stopAt = elapsed;
        const stopTimer = window.setTimeout(() => {
          setGrid((prev) => prev.map((col, i) => (i === reel ? result.grid[reel] : col)));
          setReelSpinning((prev) => prev.map((v, i) => (i === reel ? false : v)));
          setAnticipationReels((prev) => prev.map((v, i) => (i === reel ? false : v)));
          setReelJustStopped((prev) => prev.map((v, i) => (i === reel ? true : v)));
          soundEngine.playReelStop(reel, result.grid[reel].includes('SCATTER'));

          const clearBounce = window.setTimeout(() => {
            setReelJustStopped((prev) => prev.map((v, i) => (i === reel ? false : v)));
          }, 340);
          timersRef.current.push(clearBounce);

          if (reel === 4) {
            const finishTimer = window.setTimeout(() => {
              finalizeSpinPresentation(result);
            }, 140);
            timersRef.current.push(finishTimer);
          }
        }, stopAt);

        timersRef.current.push(stopTimer);
        elapsed += isTurbo ? 95 : 235;
      }
    },
    [clearChoreographyTimers, finalizeSpinPresentation]
  );

  // Establish WebSocket lifecycle
  useEffect(() => {
    const client = new SlotWebSocketClient({
      onStatusChange: (status) => {
        setConnectionStatus(status);
        if (status === 'connected') {
          const savedSessionId = safeReadSessionId();
          client.send('SESSION_INIT', savedSessionId ? { sessionId: savedSessionId } : {});
          client.send('GET_PAYTABLE', {});
          client.send('GET_RTP', {});
        } else if (status === 'reconnecting' || status === 'disconnected') {
          // Recover cleanly if connection drops mid-spin before SPIN_RESULT arrives
          if (isSpinningRef.current && !pendingResultRef.current) {
            resetStalledSpinState();
            setAutoSpinsLeft(null);
            if (sessionRef.current) {
              setDisplayedBalance(sessionRef.current.balance);
            }
          }
        }
      },
      onLatency: (ms) => setLatencyMs(ms),
      onMessage: (envelope: WsEnvelope) => {
        switch (envelope.type) {
          case 'SESSION_STATE': {
            const state = envelope.payload as SessionState;
            safeSaveSessionId(state.sessionId);
            setSession(state);
            setJackpots(state.jackpots);
            if (!isSpinningRef.current) {
              setDisplayedBalance(state.balance);
              setGrid(state.currentGrid);
            }
            break;
          }
          case 'SPIN_RESULT': {
            const result = envelope.payload as SpinResult;
            choreographSpinLanding(result);
            break;
          }
          case 'PAYTABLE': {
            setPaytable(envelope.payload as PaytableData);
            break;
          }
          case 'RTP_SPEC': {
            setRtpSpec(envelope.payload as RtpSpecData);
            break;
          }
          case 'JACKPOT_UPDATE': {
            setJackpots(envelope.payload as JackpotPool);
            break;
          }
          case 'BIG_WIN_BROADCAST': {
            setTicker(envelope.payload as BigWinBroadcast);
            break;
          }
          case 'ERROR': {
            const err = envelope.payload as WsErrorPayload;
            resetStalledSpinState();
            setAutoSpinsLeft(null);
            if (sessionRef.current) {
              setDisplayedBalance(sessionRef.current.balance);
            }
            pushError(err.message || 'Server error');
            break;
          }
          default:
            break;
        }
      },
    });

    clientRef.current = client;
    client.connect();

    return () => {
      clearChoreographyTimers();
      if (errorTimerRef.current !== null) {
        window.clearTimeout(errorTimerRef.current);
      }
      client.disconnect();
    };
  }, [choreographSpinLanding, clearChoreographyTimers, pushError, resetStalledSpinState]);

  // Cycle individual winning paylines smoothly after spin finishes
  useEffect(() => {
    if (!showWins || !lastSpinResult || lastSpinResult.winningLines.length <= 1) {
      setActiveLineIndex(null);
      return;
    }

    let step = -1; // -1 = show all lines together first
    const interval = window.setInterval(() => {
      step = (step + 1) % (lastSpinResult.winningLines.length + 1);
      setActiveLineIndex(step === lastSpinResult.winningLines.length ? null : step);
    }, 1500);

    return () => window.clearInterval(interval);
  }, [showWins, lastSpinResult]);

  const spin = useCallback((): boolean => {
    const curSession = sessionRef.current;
    const client = clientRef.current;
    if (!curSession || !client || connectionStatus !== 'connected' || isSpinningRef.current) {
      return false;
    }

    const usingFreeSpin = curSession.freeSpinsRemaining > 0;
    if (!usingFreeSpin && curSession.balance < curSession.currentBet) {
      setAutoSpinsLeft(null);
      pushError('Insufficient balance — click +$1,000 to replenish demo credits!');
      return false;
    }

    const reqId = client.send('SPIN', { sessionId: curSession.sessionId });
    if (!reqId) {
      return false;
    }

    soundEngine.playSpinStart();
    setCelebration(null);
    setShowWins(false);
    setActiveLineIndex(null);
    setDisplayedWin(0);
    isSpinningRef.current = true;
    setIsSpinning(true);
    setReelSpinning([true, true, true, true, true]);
    setReelJustStopped([false, false, false, false, false]);
    setAnticipationReels([false, false, false, false, false]);

    // Optimistic balance deduction for immediate visual feel on paid spins
    if (!usingFreeSpin) {
      setDisplayedBalance(Math.max(0, curSession.balance - curSession.currentBet));
    }
    return true;
  }, [connectionStatus, pushError]);

  const quickStop = useCallback(() => {
    if (pendingResultRef.current) {
      soundEngine.playReelStop(4, false);
      finalizeSpinPresentation(pendingResultRef.current);
    }
  }, [finalizeSpinPresentation]);

  const changeBet = useCallback((betAmount: number) => {
    const curSession = sessionRef.current;
    const client = clientRef.current;
    if (!curSession || !client || isSpinningRef.current || curSession.freeSpinsRemaining > 0) {
      return;
    }
    soundEngine.playClick();
    client.send('SET_BET', { sessionId: curSession.sessionId, betAmount });
  }, []);

  const deposit = useCallback((amount = 1000) => {
    const curSession = sessionRef.current;
    const client = clientRef.current;
    if (!curSession || !client) return;
    soundEngine.playClick();
    client.send('DEPOSIT', { sessionId: curSession.sessionId, amount });
  }, []);

  const toggleMute = useCallback(() => {
    setMuted((prev) => {
      const next = !prev;
      soundEngine.setMuted(next);
      return next;
    });
  }, []);

  const toggleTurbo = useCallback(() => {
    soundEngine.playClick();
    setTurbo((prev) => !prev);
  }, []);

  const startAutoSpin = useCallback(
    (count: number) => {
      soundEngine.playClick();
      if (!isSpinningRef.current) {
        const started = spin();
        if (started) {
          setAutoSpinsLeft(computeInitialAutoSpinsRemaining(count, true));
        }
      } else {
        setAutoSpinsLeft(computeInitialAutoSpinsRemaining(count, false));
      }
    },
    [spin]
  );

  const stopAutoSpin = useCallback(() => {
    soundEngine.playClick();
    setAutoSpinsLeft(null);
  }, []);

  const reconnect = useCallback(() => {
    clientRef.current?.connect();
  }, []);

  // Autoplay scheduler
  useEffect(() => {
    if (autoSpinsLeft === null || isSpinning || celebration || connectionStatus !== 'connected') {
      return;
    }

    const delay = turbo ? 450 : lastSpinResult && lastSpinResult.totalWin > 0 ? 1550 : 750;
    const timer = window.setTimeout(() => {
      const started = spin();
      if (!started) {
        setAutoSpinsLeft(null);
        return;
      }
      if (autoSpinsLeft === 1) {
        setAutoSpinsLeft(null);
      } else if (autoSpinsLeft > 1) {
        setAutoSpinsLeft((n) => (n !== null && n > 1 ? n - 1 : null));
      }
    }, delay);

    return () => window.clearTimeout(timer);
  }, [autoSpinsLeft, isSpinning, celebration, connectionStatus, turbo, lastSpinResult, spin]);

  const canSpin =
    connectionStatus === 'connected' &&
    session !== null &&
    (session.freeSpinsRemaining > 0 || session.balance >= session.currentBet);

  return {
    connectionStatus,
    latencyMs,
    session,
    jackpots,
    paytable,
    rtpSpec,
    ticker,
    errorMessage,
    grid,
    reelSpinning,
    reelJustStopped,
    anticipationReels,
    isSpinning,
    lastSpinResult,
    showWins,
    activeLineIndex,
    displayedBalance,
    displayedWin,
    celebration,
    turbo,
    muted,
    autoSpinsLeft,
    canSpin,
    spin,
    quickStop,
    changeBet,
    deposit,
    toggleMute,
    toggleTurbo,
    startAutoSpin,
    stopAutoSpin,
    reconnect,
    dismissCelebration,
  };
}
