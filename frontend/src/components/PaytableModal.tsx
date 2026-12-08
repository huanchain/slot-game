import React, { useState } from 'react';
import { X } from 'lucide-react';
import type { PaytableData } from '../types/slot';
import { SymbolArt } from './SymbolArt';

interface PaytableModalProps {
  open: boolean;
  paytable: PaytableData | null;
  currentBet: number;
  lineBet: number;
  onClose: () => void;
}

export const PaytableModal: React.FC<PaytableModalProps> = ({
  open,
  paytable,
  currentBet,
  lineBet,
  onClose,
}) => {
  const [tab, setTab] = useState<'symbols' | 'features' | 'paylines'>('symbols');

  if (!open) return null;

  const formatPrize = (mult: number, basis: 'LINE_BET' | 'TOTAL_BET') => {
    const unit = basis === 'TOTAL_BET' ? currentBet : lineBet;
    return `$${(mult * unit).toFixed(2)}`;
  };

  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true" aria-label="Paytable">
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h2 className="modal-title">LOST SLOT — PAYTABLE &amp; RULES</h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close paytable">
            <X size={18} />
          </button>
        </div>

        <div className="modal-tabs">
          <button
            type="button"
            className={`modal-tab ${tab === 'symbols' ? 'active' : ''}`}
            onClick={() => setTab('symbols')}
          >
            Symbol Payouts (Bet ${currentBet.toFixed(2)})
          </button>
          <button
            type="button"
            className={`modal-tab ${tab === 'features' ? 'active' : ''}`}
            onClick={() => setTab('features')}
          >
            Bonus &amp; Jackpots
          </button>
          <button
            type="button"
            className={`modal-tab ${tab === 'paylines' ? 'active' : ''}`}
            onClick={() => setTab('paylines')}
          >
            20 Paylines
          </button>
        </div>

        <div className="modal-body">
          {!paytable ? (
            <p style={{ color: 'var(--text-muted)' }}>Loading live paytable over WebSocket…</p>
          ) : tab === 'symbols' ? (
            <div className="paytable-grid">
              {paytable.symbols.map((sym) => (
                <div key={sym.code} className="paytable-card">
                  <div className="paytable-icon">
                    <SymbolArt symbol={sym.code} />
                  </div>
                  <div className="paytable-info">
                    <h4>{sym.displayName}</h4>
                    <div className="paytable-rows">
                      <span>
                        <em>5×</em> <strong>{formatPrize(sym.payout5, sym.payoutBasis)}</strong>
                      </span>
                      <span>
                        <em>4×</em> <strong>{formatPrize(sym.payout4, sym.payoutBasis)}</strong>
                      </span>
                      <span>
                        <em>3×</em> <strong>{formatPrize(sym.payout3, sym.payoutBasis)}</strong>
                      </span>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          ) : tab === 'features' ? (
            <div className="feature-rules">
              <div className="rule-card">
                <h4>Lost Relic Compass (WILD)</h4>
                <p>{paytable.wildRule}</p>
              </div>
              <div className="rule-card">
                <h4>Ancient Temple Portal (SCATTER &amp; FREE SPINS)</h4>
                <p>{paytable.freeSpinsRule}</p>
              </div>
              <div className="rule-card">
                <h4>Progressive Lost Relic Jackpots</h4>
                <p>{paytable.jackpotRule}</p>
              </div>
              <div className="rule-card">
                <h4>Server-Authoritative DDD Engine</h4>
                <p>
                  Every spin outcome, payline evaluation, free-spin multiplier progression, and progressive
                  jackpot contribution is computed deterministically in the Java 21 Domain-Driven Design
                  backend and streamed in real time over WebSocket.
                </p>
              </div>
            </div>
          ) : (
            <div className="paylines-showcase">
              {paytable.paylines.map((line) => (
                <div key={line.lineNumber} className="mini-payline-card">
                  <span className="mini-payline-title" style={{ color: line.colorHex }}>
                    LINE {line.lineNumber}
                  </span>
                  <div className="mini-grid">
                    {[0, 1, 2].map((row) =>
                      [0, 1, 2, 3, 4].map((reel) => {
                        const active = line.rows[reel] === row;
                        return (
                          <span
                            key={`${reel}-${row}`}
                            className="mini-cell"
                            style={
                              active
                                ? { backgroundColor: line.colorHex, boxShadow: `0 0 6px ${line.colorHex}` }
                                : undefined
                            }
                          />
                        );
                      })
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
