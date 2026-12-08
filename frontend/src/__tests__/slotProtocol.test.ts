import { describe, expect, it } from 'vitest';
import {
  computeInitialAutoSpinsRemaining,
  computeScatterAnticipationReels,
} from '../hooks/useSlotGame';
import { resolveWebSocketUrl } from '../services/slotWebSocket';
import type { SymbolCode } from '../types/slot';

describe('Lost Slot WebSocket, Autoplay & Anticipation Helpers', () => {
  it('resolves ws/wss endpoint cleanly from browser location or env override', () => {
    expect(resolveWebSocketUrl('wss://play.lostslot.io/ws/slot')).toBe('wss://play.lostslot.io/ws/slot');
    expect(resolveWebSocketUrl('', { protocol: 'http:', host: 'localhost:5173' })).toBe(
      'ws://localhost:5173/ws/slot'
    );
    expect(resolveWebSocketUrl('', { protocol: 'https:', host: 'lostslot.example.com' })).toBe(
      'wss://lostslot.example.com/ws/slot'
    );
  });

  it('activates scatter anticipation on reels following two landed scatters', () => {
    const gridWithTwoEarlyScatters: SymbolCode[][] = [
      ['SCATTER', 'ACE', 'KING'],
      ['QUEEN', 'SCATTER', 'JACK'],
      ['IDOL', 'CHEST', 'AMULET'],
      ['EXPLORER', 'ACE', 'SCATTER'],
      ['KING', 'QUEEN', 'JACK'],
    ];

    expect(computeScatterAnticipationReels(gridWithTwoEarlyScatters)).toEqual([
      false,
      false,
      true,
      true,
      true,
    ]);
  });

  it('does not activate scatter anticipation when fewer than two scatters appear early', () => {
    const gridWithOneScatter: SymbolCode[][] = [
      ['SCATTER', 'ACE', 'KING'],
      ['QUEEN', 'WILD', 'JACK'],
      ['IDOL', 'CHEST', 'AMULET'],
      ['EXPLORER', 'ACE', 'KING'],
      ['KING', 'QUEEN', 'SCATTER'],
    ];

    expect(computeScatterAnticipationReels(gridWithOneScatter)).toEqual([
      false,
      false,
      false,
      false,
      false,
    ]);
  });

  it('schedules exact N total spins for autoplay without N+1 off-by-one overflow', () => {
    // Immediate launch counts as spin #1 -> 10 requested schedules 9 more (= 10 total)
    expect(computeInitialAutoSpinsRemaining(10, true)).toBe(9);
    expect(computeInitialAutoSpinsRemaining(1, true)).toBeNull();
    expect(computeInitialAutoSpinsRemaining(-1, true)).toBe(-1);
    // Deferred launch (already spinning) queues all N spins
    expect(computeInitialAutoSpinsRemaining(10, false)).toBe(10);
    expect(computeInitialAutoSpinsRemaining(0, false)).toBeNull();
  });
});
