import React, { useMemo } from 'react';
import { ALL_SYMBOLS, type SymbolCode } from '../types/slot';
import { SymbolArt } from './SymbolArt';

interface ReelColumnProps {
  reelIndex: number;
  symbols: SymbolCode[];
  isSpinning: boolean;
  justStopped: boolean;
  anticipation: boolean;
  turbo: boolean;
  hasAnyWin: boolean;
  winningRows: Map<number, string>; // row -> highlight hex color
  scatterRows: Set<number>;
}

export const ReelColumn: React.FC<ReelColumnProps> = ({
  reelIndex,
  symbols,
  isSpinning,
  justStopped,
  anticipation,
  turbo,
  hasAnyWin,
  winningRows,
  scatterRows,
}) => {
  // Deterministic shuffled reel strip for smooth CSS vertical spin loop
  const stripSymbols = useMemo(() => {
    const seq: SymbolCode[] = [];
    for (let i = 0; i < 8; i++) {
      seq.push(ALL_SYMBOLS[(i * 3 + reelIndex * 2) % ALL_SYMBOLS.length]);
    }
    return [...seq, ...seq];
  }, [reelIndex]);

  const spinSpeed = turbo ? '0.16s' : anticipation ? '0.19s' : '0.24s';

  return (
    <div
      className={`reel-column ${justStopped ? 'just-stopped' : ''} ${anticipation ? 'anticipation' : ''}`}
      data-reel={reelIndex}
    >
      <div className="reel-cells">
        {symbols.map((symbol, row) => {
          const winColor = winningRows.get(row);
          const isScatterHit = scatterRows.has(row);
          const isHighlighted = Boolean(winColor) || isScatterHit;
          const isDimmed = !isSpinning && hasAnyWin && !isHighlighted;

          return (
            <div
              key={`${reelIndex}-${row}`}
              className={`symbol-cell ${winColor ? 'winning' : ''} ${isScatterHit ? 'scatter-hit' : ''} ${
                isDimmed ? 'dimmed' : ''
              }`}
              style={winColor ? ({ '--win-color': winColor } as React.CSSProperties) : undefined}
            >
              <SymbolArt symbol={symbol} />
            </div>
          );
        })}
      </div>

      {isSpinning && (
        <div className="reel-spin-strip" aria-hidden="true">
          <div
            className="reel-spin-track"
            style={{ '--spin-speed': spinSpeed } as React.CSSProperties}
          >
            {stripSymbols.map((sym, idx) => (
              <div key={idx} className="reel-spin-cell">
                <SymbolArt symbol={sym} />
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
