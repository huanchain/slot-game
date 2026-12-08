import React from 'react';
import { BookOpen, History, PlusCircle, Volume2, VolumeX, WifiOff } from 'lucide-react';
import type { BigWinBroadcast, ConnectionStatus } from '../types/slot';

interface TopBarProps {
  connectionStatus: ConnectionStatus;
  latencyMs: number | null;
  playerId: string | null;
  muted: boolean;
  ticker: BigWinBroadcast | null;
  onToggleMute: () => void;
  onOpenPaytable: () => void;
  onOpenHistory: () => void;
  onDeposit: () => void;
  onReconnect: () => void;
}

export const TopBar: React.FC<TopBarProps> = ({
  connectionStatus,
  latencyMs,
  playerId,
  muted,
  ticker,
  onToggleMute,
  onOpenPaytable,
  onOpenHistory,
  onDeposit,
  onReconnect,
}) => {
  const statusLabel =
    connectionStatus === 'connected'
      ? 'WS LIVE'
      : connectionStatus === 'reconnecting'
        ? 'RECONNECTING'
        : connectionStatus === 'connecting'
          ? 'CONNECTING'
          : 'OFFLINE';

  return (
    <header className="top-bar">
      <div className="top-bar-left">
        <div className={`ws-pill ${connectionStatus}`} title="WebSocket connection to Java DDD backend">
          <span className="ws-dot" />
          <span>{statusLabel}</span>
          {connectionStatus === 'connected' && latencyMs !== null && (
            <span className="ws-latency">{latencyMs}ms</span>
          )}
        </div>

        {connectionStatus === 'disconnected' && (
          <button type="button" className="icon-btn" onClick={onReconnect}>
            <WifiOff size={14} />
            Retry
          </button>
        )}

        {playerId && <span className="player-chip">{playerId}</span>}
      </div>

      <div className="ticker-banner" aria-live="polite">
        <span className="ticker-tag">{ticker ? 'BIG WIN' : 'LIVE'}</span>
        <span className="ticker-text">
          {ticker
            ? `${ticker.playerId} won $${ticker.amount.toLocaleString('en-US', { minimumFractionDigits: 2 })} (${ticker.winTier.replace(/_/g, ' ')})!`
            : '20 Paylines • Wild Compass • Temple Portal Free Spins up to 5× Multiplier'}
        </span>
      </div>

      <div className="top-bar-right">
        <button
          type="button"
          className="icon-btn deposit-btn"
          onClick={onDeposit}
          disabled={connectionStatus !== 'connected'}
          title="Add $1,000 demo credits via WebSocket"
        >
          <PlusCircle size={15} />
          <span>+$1,000</span>
        </button>

        <button type="button" className="icon-btn" onClick={onOpenHistory} title="Spin History">
          <History size={15} />
          <span>History</span>
        </button>

        <button type="button" className="icon-btn" onClick={onOpenPaytable} title="Paytable & Rules">
          <BookOpen size={15} />
          <span>Paytable</span>
        </button>

        <button
          type="button"
          className="icon-btn"
          onClick={onToggleMute}
          aria-label={muted ? 'Unmute sound effects' : 'Mute sound effects'}
          title={muted ? 'Unmute Sound FX' : 'Mute Sound FX'}
        >
          {muted ? <VolumeX size={16} /> : <Volume2 size={16} />}
        </button>
      </div>
    </header>
  );
};
