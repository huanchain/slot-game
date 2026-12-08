import React, { useState } from 'react';
import { X } from 'lucide-react';
import type { PaytableData, RtpSpecData } from '../types/slot';
import { SymbolArt } from './SymbolArt';

interface PaytableModalProps {
  open: boolean;
  paytable: PaytableData | null;
  rtpSpec: RtpSpecData | null;
  currentBet: number;
  lineBet: number;
  onClose: () => void;
}

export const PaytableModal: React.FC<PaytableModalProps> = ({
  open,
  paytable,
  rtpSpec,
  currentBet,
  lineBet,
  onClose,
}) => {
  const [tab, setTab] = useState<'symbols' | 'features' | 'paylines' | 'rtp'>('symbols');

  if (!open) return null;

  const formatPrize = (mult: number, basis: 'LINE_BET' | 'TOTAL_BET') => {
    const unit = basis === 'TOTAL_BET' ? currentBet : lineBet;
    return `$${(mult * unit).toFixed(2)}`;
  };

  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true" aria-label="Paytable">
      <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h2 className="modal-title">LOST SLOT — PAYTABLE &amp; RTP</h2>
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
            Symbol Payouts (${currentBet.toFixed(2)})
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
          <button
            type="button"
            className={`modal-tab ${tab === 'rtp' ? 'active' : ''}`}
            onClick={() => setTab('rtp')}
          >
            RTP &amp; Fairness
          </button>
        </div>

        <div className="modal-body">
          {tab === 'rtp' ? (
            !rtpSpec ? (
              <p style={{ color: 'var(--text-muted)' }}>Loading live RTP specification over WebSocket…</p>
            ) : (
              <div className="feature-rules">
                <div className="rtp-kpi-grid">
                  <div className="rtp-kpi-card highlight">
                    <span>Certified Total RTP</span>
                    <strong>{rtpSpec.certifiedTotalRtpPercent.toFixed(2)}%</strong>
                    <em>± {rtpSpec.confidenceInterval95Percent.toFixed(2)}% (95% CI)</em>
                  </div>
                  <div className="rtp-kpi-card">
                    <span>Hit Frequency</span>
                    <strong>{rtpSpec.hitFrequencyPercent.toFixed(2)}%</strong>
                    <em>House Edge {rtpSpec.houseEdgePercent.toFixed(2)}%</em>
                  </div>
                  <div className="rtp-kpi-card">
                    <span>Free Spins Trigger</span>
                    <strong>{rtpSpec.freeSpinTriggerRatePercent.toFixed(2)}%</strong>
                    <em>~1 in {Math.round(100 / rtpSpec.freeSpinTriggerRatePercent)} spins</em>
                  </div>
                  <div className="rtp-kpi-card">
                    <span>Volatility (SD)</span>
                    <strong>{rtpSpec.standardDeviation.toFixed(2)}</strong>
                    <em>{rtpSpec.volatilityRating.replace('_', ' ')}</em>
                  </div>
                </div>

                <div className="rule-card">
                  <h4>RTP Breakdown ({rtpSpec.verifiedSampleSpins.toLocaleString('en-US')} Simulated Spins)</h4>
                  <div className="rtp-bars">
                    {[
                      { label: 'Base Game Lines', value: rtpSpec.baseLineRtpPercent, color: '#f59e0b' },
                      { label: 'Free Spins Bonus (2×–5×)', value: rtpSpec.freeSpinsRtpPercent, color: '#10b981' },
                      { label: 'Progressive Jackpots', value: rtpSpec.jackpotRtpPercent, color: '#c084fc' },
                      { label: 'Base Game Scatters', value: rtpSpec.baseScatterRtpPercent, color: '#38bdf8' },
                    ].map((row) => (
                      <div key={row.label} className="rtp-bar-row">
                        <div className="rtp-bar-head">
                          <span>{row.label}</span>
                          <strong>{row.value.toFixed(2)}%</strong>
                        </div>
                        <div className="rtp-bar-track">
                          <div
                            className="rtp-bar-fill"
                            style={{
                              width: `${Math.min(100, (row.value / rtpSpec.certifiedTotalRtpPercent) * 100)}%`,
                              backgroundColor: row.color,
                            }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="rule-card">
                  <h4>Virtual Reel Cycle &amp; Model Audit</h4>
                  <p>
                    Model <code>{rtpSpec.mathModelVersion}</code> uses 5 calibrated{' '}
                    <strong>{rtpSpec.reelStripLengths[0]}-stop</strong> virtual reels (
                    <strong>{rtpSpec.totalReelCombinations.toLocaleString('en-US')}</strong> combinations) across{' '}
                    {rtpSpec.paylineCount} fixed paylines. Max win observed in certification:{' '}
                    <strong>{rtpSpec.maxObservedWinMultiplier.toLocaleString('en-US')}× Bet</strong>. Streamed
                    directly from Java DDD backend over WebSocket (<code>GET_RTP → RTP_SPEC</code>).
                  </p>
                </div>
              </div>
            )
          ) : !paytable ? (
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
