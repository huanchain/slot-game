import React, { useMemo } from 'react';
import type { ScatterWin, SymbolCode, WinningLine } from '../types/slot';
import { PaylineOverlay } from './PaylineOverlay';
import { ReelColumn } from './ReelColumn';

interface ReelGridProps {
  grid: SymbolCode[][];
  reelSpinning: boolean[];
  reelJustStopped: boolean[];
  anticipationReels: boolean[];
  turbo: boolean;
  winningLines: WinningLine[];
  activeLineIndex: number | null;
  scatterWin: ScatterWin | null;
  showWins: boolean;
}

const LEFT_LINES = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
const RIGHT_LINES = [11, 12, 13, 14, 15, 16, 17, 18, 19, 20];

export const ReelGrid: React.FC<ReelGridProps> = ({
  grid,
  reelSpinning,
  reelJustStopped,
  anticipationReels,
  turbo,
  winningLines,
  activeLineIndex,
  scatterWin,
  showWins,
}) => {
  const activeLines = useMemo(() => {
    if (!showWins) return [];
    if (activeLineIndex !== null && winningLines[activeLineIndex]) {
      return [winningLines[activeLineIndex]];
    }
    return winningLines;
  }, [showWins, winningLines, activeLineIndex]);

  const litLineColors = useMemo(() => {
    const map = new Map<number, string>();
    for (const line of activeLines) {
      map.set(line.paylineNumber, line.colorHex);
    }
    return map;
  }, [activeLines]);

  const winningCellsByReel = useMemo(() => {
    const perReel = Array.from({ length: 5 }, () => new Map<number, string>());
    for (const line of activeLines) {
      for (const pos of line.positions) {
        if (!perReel[pos.reel].has(pos.row)) {
          perReel[pos.reel].set(pos.row, line.colorHex);
        }
      }
    }
    return perReel;
  }, [activeLines]);

  const scatterCellsByReel = useMemo(() => {
    const perReel = Array.from({ length: 5 }, () => new Set<number>());
    if (showWins && scatterWin) {
      for (const pos of scatterWin.positions) {
        perReel[pos.reel].add(pos.row);
      }
    }
    return perReel;
  }, [showWins, scatterWin]);

  const hasAnyWin = showWins && (winningLines.length > 0 || Boolean(scatterWin));

  return (
    <section className="cabinet-outer" aria-label="Lost Slot 5 by 3 Reel Cabinet">
      <div className="cabinet-inner">
        <div className="payline-pillar" aria-hidden="true">
          {LEFT_LINES.map((num) => {
            const color = litLineColors.get(num);
            return (
              <span
                key={num}
                className={`payline-badge ${color ? 'lit' : ''}`}
                style={color ? ({ '--line-color': color } as React.CSSProperties) : undefined}
              >
                {num}
              </span>
            );
          })}
        </div>

        <div className="reels-viewport">
          {grid.map((column, reelIndex) => (
            <ReelColumn
              key={reelIndex}
              reelIndex={reelIndex}
              symbols={column}
              isSpinning={reelSpinning[reelIndex]}
              justStopped={reelJustStopped[reelIndex]}
              anticipation={anticipationReels[reelIndex]}
              turbo={turbo}
              hasAnyWin={hasAnyWin}
              winningRows={winningCellsByReel[reelIndex]}
              scatterRows={scatterCellsByReel[reelIndex]}
            />
          ))}

          {showWins && (
            <PaylineOverlay
              winningLines={winningLines}
              activeLineIndex={activeLineIndex}
              scatterWin={scatterWin}
            />
          )}
        </div>

        <div className="payline-pillar" aria-hidden="true">
          {RIGHT_LINES.map((num) => {
            const color = litLineColors.get(num);
            return (
              <span
                key={num}
                className={`payline-badge ${color ? 'lit' : ''}`}
                style={color ? ({ '--line-color': color } as React.CSSProperties) : undefined}
              >
                {num}
              </span>
            );
          })}
        </div>
      </div>
    </section>
  );
};
