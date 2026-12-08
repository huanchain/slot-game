import { describe, expect, it } from 'vitest';
import { computeScatterAnticipationReels } from '../hooks/useSlotGame';
import { resolveWebSocketUrl } from '../services/slotWebSocket';
import type { SymbolCode } from '../types/slot';

describe('Lost Slot WebSocket & Anticipation Helpers', () => {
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
});
