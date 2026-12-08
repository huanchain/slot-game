import React, { useEffect, useRef, useState } from 'react';
import { Flame, Sparkles } from 'lucide-react';
import type { JackpotPool } from '../types/slot';

interface JackpotBarProps {
  jackpots: JackpotPool;
  freeSpinsRemaining: number;
  freeSpinMultiplier: number;
}

function useSmoothNumber(target: number, durationMs = 450): number {
  const [display, setDisplay] = useState(target);
  const displayRef = useRef(target);

  useEffect(() => {
    const startVal = displayRef.current;
    const diff = target - startVal;
    if (Math.abs(diff) < 0.005) {
      displayRef.current = target;
      setDisplay(target);
      return;
    }

    let rafId = 0;
    const startTime = performance.now();

    const tick = (now: number) => {
      const progress = Math.min(1, (now - startTime) / durationMs);
      const eased = 1 - Math.pow(1 - progress, 3);
      const next = startVal + diff * eased;
      displayRef.current = next;
      setDisplay(next);
      if (progress < 1) {
        rafId = requestAnimationFrame(tick);
      }
    };

    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, [target, durationMs]);

  return display;
}

const formatMoney = (value: number) =>
  `$${value.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;

export const JackpotBar: React.FC<JackpotBarProps> = ({
  jackpots,
  freeSpinsRemaining,
  freeSpinMultiplier,
}) => {
  const mini = useSmoothNumber(jackpots.mini);
  const minor = useSmoothNumber(jackpots.minor);
  const major = useSmoothNumber(jackpots.major);
  const grand = useSmoothNumber(jackpots.grand);

  return (
    <section className="header-crown">
      <div className="brand-plaque">
        <span className="brand-gem" />
        <h1 className="brand-title">LOST SLOT</h1>
        <span className="brand-gem" />
      </div>

      <div className="jackpot-grid" aria-label="Progressive Lost Relic Jackpots">
        <div className="jackpot-card mini">
          <span className="jackpot-label">MINI</span>
          <span className="jackpot-amount">{formatMoney(mini)}</span>
        </div>
        <div className="jackpot-card minor">
          <span className="jackpot-label">MINOR</span>
          <span className="jackpot-amount">{formatMoney(minor)}</span>
        </div>
        <div className="jackpot-card major">
          <span className="jackpot-label">MAJOR</span>
          <span className="jackpot-amount">{formatMoney(major)}</span>
        </div>
        <div className="jackpot-card grand">
          <span className="jackpot-label">GRAND</span>
          <span className="jackpot-amount">{formatMoney(grand)}</span>
        </div>
      </div>

      {freeSpinsRemaining > 0 && (
        <div className="free-spins-hud" role="status">
          <div className="fs-stat">
            <Sparkles size={17} color="#6ee7b7" />
            <span>FREE SPINS LEFT</span>
            <span className="fs-badge">{freeSpinsRemaining}</span>
          </div>
          <div className="fs-stat">
            <Flame size={17} color="#fde047" />
            <span>RELIC MULTIPLIER</span>
            <span className="fs-badge">{freeSpinMultiplier}×</span>
          </div>
        </div>
      )}
    </section>
  );
};
