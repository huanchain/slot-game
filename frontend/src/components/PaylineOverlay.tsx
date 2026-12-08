import React from 'react';
import type { ScatterWin, WinningLine } from '../types/slot';

interface PaylineOverlayProps {
  winningLines: WinningLine[];
  activeLineIndex: number | null; // null => show all winning lines together
  scatterWin: ScatterWin | null;
}

/**
 * Computes normalized SVG coordinates inside a 500x300 viewBox for cell (reel 0..4, row 0..2).
 */
function cellCenter(reel: number, row: number): { x: number; y: number } {
  return {
    x: reel * 100 + 50,
    y: row * 100 + 50,
  };
}

export const PaylineOverlay: React.FC<PaylineOverlayProps> = ({
  winningLines,
  activeLineIndex,
  scatterWin,
}) => {
  if (winningLines.length === 0 && !scatterWin) {
    return null;
  }

  const linesToRender =
    activeLineIndex !== null && winningLines[activeLineIndex]
      ? [winningLines[activeLineIndex]]
      : winningLines;

  const focusedLine =
    activeLineIndex !== null && winningLines[activeLineIndex]
      ? winningLines[activeLineIndex]
      : winningLines.length === 1
        ? winningLines[0]
        : null;

  return (
    <div className="payline-overlay" aria-hidden="true">
      <svg className="payline-svg" viewBox="0 0 500 300" preserveAspectRatio="none">
        {linesToRender.map((line) => {
          const pts = line.positions
            .map((pos) => {
              const { x, y } = cellCenter(pos.reel, pos.row);
              return `${x},${y}`;
            })
            .join(' ');

          return (
            <g key={`${line.paylineNumber}-${activeLineIndex ?? 'all'}`}>
              <polyline
                className="payline-path-glow"
                points={pts}
                stroke={line.colorHex}
                strokeWidth="12"
              />
              <polyline
                className="payline-path-core"
                points={pts}
                stroke={line.colorHex}
                strokeWidth="4.5"
              />
              {line.positions.map((pos) => {
                const { x, y } = cellCenter(pos.reel, pos.row);
                return (
                  <circle
                    key={`${pos.reel}-${pos.row}`}
                    cx={x}
                    cy={y}
                    r="6"
                    fill="#fffef2"
                    stroke={line.colorHex}
                    strokeWidth="3"
                  />
                );
              })}
            </g>
          );
        })}
      </svg>

      {focusedLine && (
        <div className="win-callout-pill">
          <span className="win-callout-dot" style={{ backgroundColor: focusedLine.colorHex }} />
          <span>
            LINE {focusedLine.paylineNumber} • {focusedLine.matchCount}× {focusedLine.matchedSymbol}
            {focusedLine.appliedMultiplier > 1 ? ` (${focusedLine.appliedMultiplier}×)` : ''}
          </span>
          <span className="win-callout-payout">+${focusedLine.payout.toFixed(2)}</span>
        </div>
      )}

      {!focusedLine && scatterWin && (
        <div className="win-callout-pill" style={{ borderColor: '#34d399' }}>
          <span className="win-callout-dot" style={{ backgroundColor: '#10b981' }} />
          <span>
            {scatterWin.scatterCount}× SCATTER • +{scatterWin.awardedFreeSpins} FREE SPINS
          </span>
          <span className="win-callout-payout">+${scatterWin.payout.toFixed(2)}</span>
        </div>
      )}
    </div>
  );
};
