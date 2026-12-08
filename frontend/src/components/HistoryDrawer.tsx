import React from 'react';
import { X } from 'lucide-react';
import type { SpinHistoryItem } from '../types/slot';

interface HistoryDrawerProps {
  open: boolean;
  totalSpins: number;
  totalWagered: number;
  totalWon: number;
  history: SpinHistoryItem[];
  onClose: () => void;
}

export const HistoryDrawer: React.FC<HistoryDrawerProps> = ({
  open,
  totalSpins,
  totalWagered,
  totalWon,
  history,
  onClose,
}) => {
  if (!open) return null;

  const net = totalWon - totalWagered;
  const sessionRtp = totalWagered > 0 ? (totalWon / totalWagered) * 100 : null;

  return (
    <div className="drawer-backdrop" onClick={onClose} role="dialog" aria-modal="true" aria-label="Spin History">
      <aside className="drawer-panel" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h2 className="modal-title" style={{ fontSize: 17 }}>
            SESSION LEDGER
          </h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close spin history">
            <X size={18} />
          </button>
        </div>

        <div className="drawer-stats">
          <div className="drawer-stat">
            <span>Total Spins</span>
            <strong>{totalSpins}</strong>
          </div>
          <div className="drawer-stat">
            <span>Session RTP</span>
            <strong style={{ color: sessionRtp !== null && sessionRtp >= 100 ? '#34d399' : 'var(--gold-bright)' }}>
              {sessionRtp !== null ? `${sessionRtp.toFixed(1)}%` : '—'}
            </strong>
          </div>
          <div className="drawer-stat">
            <span>Total Wagered</span>
            <strong>${totalWagered.toFixed(2)}</strong>
          </div>
          <div className="drawer-stat">
            <span>Session Net</span>
            <strong style={{ color: net >= 0 ? '#34d399' : '#f87171' }}>
              {net >= 0 ? '+' : '-'}${Math.abs(net).toFixed(2)}
            </strong>
          </div>
        </div>

        <div className="history-list">
          {history.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', fontSize: 13, textAlign: 'center', marginTop: 28 }}>
              No spins recorded yet. Press SPIN to begin your expedition!
            </p>
          ) : (
            history.map((item) => (
              <div key={item.spinId} className={`history-item ${item.totalWin > 0 ? 'is-win' : ''}`}>
                <div className="history-meta">
                  <div className="history-badges">
                    {item.freeSpinUsed && (
                      <span className="mini-tag fs">FREE {item.appliedMultiplier}×</span>
                    )}
                    {item.winTier !== 'NONE' && (
                      <span className="mini-tag tier">{item.winTier.replace('_', ' ')}</span>
                    )}
                    {item.jackpotTier && (
                      <span className="mini-tag tier">{item.jackpotTier} JP</span>
                    )}
                    {item.awardedFreeSpins > 0 && (
                      <span className="mini-tag fs">+{item.awardedFreeSpins} FS</span>
                    )}
                  </div>
                  <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>
                    {item.winningLineCount} win line{item.winningLineCount === 1 ? '' : 's'} • Bal $
                    {item.balanceAfter.toFixed(2)}
                  </span>
                </div>

                <div className="history-amounts">
                  <div className={`history-win ${item.totalWin <= 0 ? 'zero' : ''}`}>
                    {item.totalWin > 0 ? `+$${item.totalWin.toFixed(2)}` : '$0.00'}
                  </div>
                  <div className="history-bet">
                    {item.freeSpinUsed ? 'Free Spin' : `Bet $${item.wagered.toFixed(2)}`}
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      </aside>
    </div>
  );
};
