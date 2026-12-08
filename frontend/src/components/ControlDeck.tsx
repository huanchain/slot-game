import React, { useEffect, useState } from 'react';
import { Minus, Plus, Repeat, RotateCw, Square, Zap } from 'lucide-react';

interface ControlDeckProps {
  balance: number;
  currentBet: number;
  allowedBets: number[];
  lastWin: number;
  freeSpinsRemaining: number;
  freeSpinMultiplier: number;
  isSpinning: boolean;
  canSpin: boolean;
  turbo: boolean;
  autoSpinsLeft: number | null; // null => off, -1 => infinite, >0 => countdown
  onSpin: () => void;
  onQuickStop: () => void;
  onChangeBet: (bet: number) => void;
  onToggleTurbo: () => void;
  onStartAutoSpin: (count: number) => void;
  onStopAutoSpin: () => void;
}

const fmt = (val: number) =>
  `$${val.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;

export const ControlDeck: React.FC<ControlDeckProps> = ({
  balance,
  currentBet,
  allowedBets,
  lastWin,
  freeSpinsRemaining,
  freeSpinMultiplier,
  isSpinning,
  canSpin,
  turbo,
  autoSpinsLeft,
  onSpin,
  onQuickStop,
  onChangeBet,
  onToggleTurbo,
  onStartAutoSpin,
  onStopAutoSpin,
}) => {
  const [autoMenuOpen, setAutoMenuOpen] = useState(false);
  const [animatedWin, setAnimatedWin] = useState(lastWin);

  useEffect(() => {
    if (lastWin <= 0) {
      setAnimatedWin(0);
      return;
    }
    let raf = 0;
    const duration = Math.min(1100, 350 + lastWin * 4);
    const start = performance.now();
    const tick = (now: number) => {
      const p = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - p, 3);
      setAnimatedWin(lastWin * eased);
      if (p < 1) {
        raf = requestAnimationFrame(tick);
      }
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [lastWin]);

  const betIndex = allowedBets.findIndex((b) => Math.abs(b - currentBet) < 0.001);
  const betLocked = isSpinning || freeSpinsRemaining > 0;
  const canDecrease = !betLocked && betIndex > 0;
  const canIncrease = !betLocked && betIndex >= 0 && betIndex < allowedBets.length - 1;
  const maxBet = allowedBets[allowedBets.length - 1] ?? 100;
  const winMultiple = currentBet > 0 && lastWin > 0 ? lastWin / currentBet : 0;

  const isAutoActive = autoSpinsLeft !== null;

  const handlePrimaryPress = () => {
    if (isSpinning) {
      onQuickStop();
    } else {
      onSpin();
    }
  };

  return (
    <footer className="control-deck">
      {/* Balance */}
      <div className="metric-box">
        <div className="metric-label">
          <span>BALANCE</span>
          <span className="metric-sub">20 LINES</span>
        </div>
        <div className="metric-value">{fmt(balance)}</div>
      </div>

      {/* Bet Selector */}
      <div className="metric-box">
        <div className="metric-label">
          <span>TOTAL BET</span>
          {freeSpinsRemaining > 0 && <span className="metric-sub">LOCKED (FS)</span>}
        </div>
        <div className="bet-controls">
          <button
            type="button"
            className="bet-step-btn"
            disabled={!canDecrease}
            onClick={() => canDecrease && onChangeBet(allowedBets[betIndex - 1])}
            aria-label="Decrease bet"
          >
            <Minus size={15} />
          </button>
          <span className="metric-value gold" style={{ flex: 1, textAlign: 'center' }}>
            {fmt(currentBet)}
          </span>
          <button
            type="button"
            className="bet-step-btn"
            disabled={!canIncrease}
            onClick={() => canIncrease && onChangeBet(allowedBets[betIndex + 1])}
            aria-label="Increase bet"
          >
            <Plus size={15} />
          </button>
          <button
            type="button"
            className="bet-max-btn"
            disabled={betLocked || currentBet === maxBet}
            onClick={() => onChangeBet(maxBet)}
          >
            MAX
          </button>
        </div>
      </div>

      {/* Sculptural Central Spin Orb */}
      <div className="spin-btn-wrap">
        <button
          type="button"
          className={`spin-btn ${isSpinning ? 'spinning' : ''} ${freeSpinsRemaining > 0 ? 'free-mode' : ''}`}
          disabled={!isSpinning && !canSpin}
          onClick={handlePrimaryPress}
          title="Spin Reels (Spacebar)"
        >
          {isSpinning ? (
            <>
              <Square size={20} fill="currentColor" />
              <span className="spin-btn-label">STOP</span>
            </>
          ) : freeSpinsRemaining > 0 ? (
            <>
              <RotateCw size={22} />
              <span className="spin-btn-label">FREE</span>
              <span className="spin-btn-sub">
                {freeSpinsRemaining} • {freeSpinMultiplier}×
              </span>
            </>
          ) : (
            <>
              <RotateCw size={24} />
              <span className="spin-btn-label">SPIN</span>
              <span className="spin-btn-sub">SPACE</span>
            </>
          )}
        </button>
      </div>

      {/* Win Display */}
      <div className={`metric-box ${lastWin > 0 ? 'win-highlight' : ''}`}>
        <div className="metric-label">
          <span>WIN</span>
          {winMultiple >= 1 && <span className="metric-sub">{winMultiple.toFixed(1)}× BET</span>}
        </div>
        <div className="metric-value gold">{fmt(animatedWin)}</div>
      </div>

      {/* Auto & Turbo Controls */}
      <div className="action-cluster">
        <button
          type="button"
          className={`toggle-pill ${turbo ? 'active' : ''}`}
          onClick={onToggleTurbo}
          title="Toggle Turbo Spin Speed"
        >
          <Zap size={15} />
          <span>TURBO</span>
        </button>

        {isAutoActive ? (
          <button
            type="button"
            className="toggle-pill auto-running"
            onClick={onStopAutoSpin}
            title="Stop Autoplay"
          >
            <Square size={13} fill="currentColor" />
            <span>{autoSpinsLeft === -1 ? 'STOP ∞' : `STOP (${autoSpinsLeft})`}</span>
          </button>
        ) : (
          <button
            type="button"
            className="toggle-pill"
            onClick={() => setAutoMenuOpen((v) => !v)}
            disabled={!canSpin && !isSpinning}
            title="Configure Autoplay"
          >
            <Repeat size={15} />
            <span>AUTO</span>
          </button>
        )}

        {autoMenuOpen && !isAutoActive && (
          <div className="auto-popover" role="menu">
            <div className="auto-popover-title">AUTOPLAY SPINS</div>
            <div className="auto-options">
              {[10, 25, 50, -1].map((count) => (
                <button
                  key={count}
                  type="button"
                  className="auto-opt-btn"
                  onClick={() => {
                    setAutoMenuOpen(false);
                    onStartAutoSpin(count);
                  }}
                >
                  {count === -1 ? '∞ Endless' : `${count} Spins`}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </footer>
  );
};
