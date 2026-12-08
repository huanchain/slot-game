import React, { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { BackgroundScene } from './components/BackgroundScene';
import { CelebrationOverlay } from './components/CelebrationOverlay';
import { ControlDeck } from './components/ControlDeck';
import { HistoryDrawer } from './components/HistoryDrawer';
import { JackpotBar } from './components/JackpotBar';
import { PaytableModal } from './components/PaytableModal';
import { ReelGrid } from './components/ReelGrid';
import { TopBar } from './components/TopBar';
import { useSlotGame } from './hooks/useSlotGame';

export const App: React.FC = () => {
  const game = useSlotGame();
  const [paytableOpen, setPaytableOpen] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);

  const freeSpinsRemaining = game.session?.freeSpinsRemaining ?? 0;
  const freeSpinMultiplier = game.session?.freeSpinMultiplier ?? 1;
  const freeSpinsMode = freeSpinsRemaining > 0;

  const { celebration, isSpinning, canSpin, spin, quickStop, dismissCelebration } = game;

  // Spacebar shortcut for Spin / Quick Stop
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.code !== 'Space' || e.repeat) return;
      if (paytableOpen || historyOpen) return;
      const target = e.target as HTMLElement | null;
      if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'BUTTON')) {
        return;
      }
      e.preventDefault();
      if (celebration) {
        dismissCelebration();
      } else if (isSpinning) {
        quickStop();
      } else if (canSpin) {
        spin();
      }
    };

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [celebration, isSpinning, canSpin, spin, quickStop, dismissCelebration, paytableOpen, historyOpen]);

  return (
    <div className={`lost-slot-app ${freeSpinsMode ? 'free-spins-mode' : ''}`}>
      <BackgroundScene freeSpinsMode={freeSpinsMode} />

      <TopBar
        connectionStatus={game.connectionStatus}
        latencyMs={game.latencyMs}
        playerId={game.session?.playerId ?? null}
        muted={game.muted}
        ticker={game.ticker}
        onToggleMute={game.toggleMute}
        onOpenPaytable={() => setPaytableOpen(true)}
        onOpenHistory={() => setHistoryOpen(true)}
        onDeposit={() => game.deposit(1000)}
        onReconnect={game.reconnect}
      />

      {game.errorMessage && (
        <div className="toast-error" role="alert">
          <AlertCircle size={17} />
          <span>{game.errorMessage}</span>
        </div>
      )}

      <main className="game-stage">
        <JackpotBar
          jackpots={game.jackpots}
          freeSpinsRemaining={freeSpinsRemaining}
          freeSpinMultiplier={freeSpinMultiplier}
        />

        <ReelGrid
          grid={game.grid}
          reelSpinning={game.reelSpinning}
          reelJustStopped={game.reelJustStopped}
          anticipationReels={game.anticipationReels}
          turbo={game.turbo}
          winningLines={game.lastSpinResult?.winningLines ?? []}
          activeLineIndex={game.activeLineIndex}
          scatterWin={game.lastSpinResult?.scatterWin ?? null}
          showWins={game.showWins}
        />
      </main>

      <ControlDeck
        balance={game.displayedBalance}
        currentBet={game.session?.currentBet ?? 5}
        allowedBets={game.session?.allowedBets ?? [1, 2, 5, 10, 20, 50, 100]}
        lastWin={game.displayedWin}
        freeSpinsRemaining={freeSpinsRemaining}
        freeSpinMultiplier={freeSpinMultiplier}
        isSpinning={game.isSpinning}
        canSpin={game.canSpin}
        turbo={game.turbo}
        autoSpinsLeft={game.autoSpinsLeft}
        onSpin={game.spin}
        onQuickStop={game.quickStop}
        onChangeBet={game.changeBet}
        onToggleTurbo={game.toggleTurbo}
        onStartAutoSpin={game.startAutoSpin}
        onStopAutoSpin={game.stopAutoSpin}
      />

      <CelebrationOverlay celebration={game.celebration} onDismiss={game.dismissCelebration} />

      <PaytableModal
        open={paytableOpen}
        paytable={game.paytable}
        rtpSpec={game.rtpSpec}
        currentBet={game.session?.currentBet ?? 5}
        lineBet={game.session?.lineBet ?? 0.25}
        onClose={() => setPaytableOpen(false)}
      />

      <HistoryDrawer
        open={historyOpen}
        totalSpins={game.session?.totalSpins ?? 0}
        totalWagered={game.session?.totalWagered ?? 0}
        totalWon={game.session?.totalWon ?? 0}
        history={game.session?.history ?? []}
        onClose={() => setHistoryOpen(false)}
      />
    </div>
  );
};

export default App;
