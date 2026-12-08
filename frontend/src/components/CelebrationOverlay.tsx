import React, { useEffect, useRef, useState } from 'react';
import type { JackpotAward, WinTier } from '../types/slot';

export interface CelebrationState {
  kind: 'WIN_TIER' | 'JACKPOT' | 'FREE_SPINS';
  tier?: WinTier;
  jackpot?: JackpotAward;
  amount?: number;
  awardedFreeSpins?: number;
}

interface CelebrationOverlayProps {
  celebration: CelebrationState | null;
  onDismiss: () => void;
}

interface CoinParticle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  size: number;
  rotation: number;
  vRot: number;
  color: string;
}

export const CelebrationOverlay: React.FC<CelebrationOverlayProps> = ({ celebration, onDismiss }) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const onDismissRef = useRef(onDismiss);
  onDismissRef.current = onDismiss;
  const [counter, setCounter] = useState(0);

  useEffect(() => {
    if (!celebration) return;

    const targetAmount = celebration.amount ?? celebration.jackpot?.amount ?? 0;
    let rafCounter = 0;
    const start = performance.now();
    const tickCounter = (now: number) => {
      const p = Math.min(1, (now - start) / 1400);
      const eased = 1 - Math.pow(1 - p, 3);
      setCounter(targetAmount * eased);
      if (p < 1) rafCounter = requestAnimationFrame(tickCounter);
    };
    rafCounter = requestAnimationFrame(tickCounter);

    const dismissTimer = window.setTimeout(() => onDismissRef.current(), 4200);

    // Canvas particle fountain
    const canvas = canvasRef.current;
    let rafCanvas = 0;
    if (canvas) {
      const ctx = canvas.getContext('2d');
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
      const isFs = celebration.kind === 'FREE_SPINS';
      const palette = isFs
        ? ['#34d399', '#6ee7b7', '#2dd4bf', '#fde047']
        : ['#ffe58f', '#f59e0b', '#fbbf24', '#fffbeb'];

      const particles: CoinParticle[] = Array.from({ length: 78 }, () => ({
        x: canvas.width / 2 + (Math.random() - 0.5) * 160,
        y: canvas.height * 0.58,
        vx: (Math.random() - 0.5) * 15,
        vy: -8 - Math.random() * 14,
        size: 7 + Math.random() * 9,
        rotation: Math.random() * Math.PI * 2,
        vRot: (Math.random() - 0.5) * 0.24,
        color: palette[Math.floor(Math.random() * palette.length)],
      }));

      const render = () => {
        if (!ctx) return;
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        for (const p of particles) {
          p.x += p.vx;
          p.y += p.vy;
          p.vy += 0.34;
          p.rotation += p.vRot;

          ctx.save();
          ctx.translate(p.x, p.y);
          ctx.rotate(p.rotation);
          ctx.fillStyle = p.color;
          ctx.beginPath();
          ctx.ellipse(0, 0, p.size, p.size * Math.max(0.3, Math.abs(Math.cos(p.rotation))), 0, 0, Math.PI * 2);
          ctx.fill();
          ctx.strokeStyle = '#78350f';
          ctx.lineWidth = 1.5;
          ctx.stroke();
          ctx.restore();
        }
        rafCanvas = requestAnimationFrame(render);
      };
      rafCanvas = requestAnimationFrame(render);
    }

    return () => {
      cancelAnimationFrame(rafCounter);
      cancelAnimationFrame(rafCanvas);
      window.clearTimeout(dismissTimer);
    };
  }, [celebration]);

  if (!celebration) return null;

  const isFreeSpins = celebration.kind === 'FREE_SPINS';
  const kicker =
    celebration.kind === 'JACKPOT'
      ? 'LOST RELIC PROGRESSIVE'
      : isFreeSpins
        ? 'TEMPLE PORTAL UNLOCKED'
        : 'ANCIENT TREASURE UNEARTHED';

  const title =
    celebration.kind === 'JACKPOT' && celebration.jackpot
      ? `${celebration.jackpot.tier} JACKPOT!`
      : isFreeSpins
        ? `+${celebration.awardedFreeSpins} FREE SPINS!`
        : celebration.tier === 'EPIC_WIN'
          ? 'EPIC WIN!'
          : celebration.tier === 'MEGA_WIN'
            ? 'MEGA WIN!'
            : 'BIG WIN!';

  return (
    <div className="celebration-backdrop" onClick={onDismiss} role="dialog" aria-modal="true">
      <canvas ref={canvasRef} className="celebration-canvas" />
      <div className={`celebration-card ${isFreeSpins ? 'freespins' : ''}`}>
        <div className="celebration-kicker">{kicker}</div>
        <div className="celebration-title">{title}</div>
        {(celebration.amount ?? celebration.jackpot?.amount ?? 0) > 0 && (
          <div className="celebration-amount">
            ${counter.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
          </div>
        )}
        <div className="celebration-hint">Click anywhere to continue</div>
      </div>
    </div>
  );
};
