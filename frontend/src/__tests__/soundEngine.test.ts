import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { soundEngine } from '../services/soundEngine';

function createMockAudioContext() {
  const createdOscillators: Array<{ start: ReturnType<typeof vi.fn>; stop: ReturnType<typeof vi.fn> }> = [];
  const resume = vi.fn().mockResolvedValue(undefined);

  class MockAudioContext {
    public state: 'suspended' | 'running' = 'suspended';
    public currentTime = 1.0;
    public destination = {};
    public resume = resume;

    createOscillator() {
      const osc = {
        type: 'sine',
        frequency: {
          setValueAtTime: vi.fn(),
          exponentialRampToValueAtTime: vi.fn(),
        },
        connect: vi.fn().mockReturnThis(),
        start: vi.fn(),
        stop: vi.fn(),
      };
      createdOscillators.push(osc);
      return osc;
    }

    createGain() {
      return {
        gain: {
          setValueAtTime: vi.fn(),
          linearRampToValueAtTime: vi.fn(),
          exponentialRampToValueAtTime: vi.fn(),
        },
        connect: vi.fn().mockReturnThis(),
      };
    }
  }

  return { MockAudioContext, createdOscillators, resume };
}

describe('SoundEngine', () => {
  const originalWindow = globalThis.window;

  beforeEach(() => {
    soundEngine.setMuted(false);
    // Reset cached AudioContext between tests
    (soundEngine as unknown as { ctx: unknown }).ctx = null;
  });

  afterEach(() => {
    Object.defineProperty(globalThis, 'window', { value: originalWindow, configurable: true });
  });

  it('plays all slot audio cues and resumes suspended AudioContext', () => {
    const { MockAudioContext, createdOscillators, resume } = createMockAudioContext();
    Object.defineProperty(globalThis, 'window', {
      value: { AudioContext: MockAudioContext },
      configurable: true,
    });

    soundEngine.playClick();
    expect(resume).toHaveBeenCalled();
    expect(createdOscillators).toHaveLength(1);

    soundEngine.playSpinStart();
    soundEngine.playReelStop(0, false); // 1 thud oscillator
    soundEngine.playReelStop(2, true);  // 1 thud + 1 scatter bell = 2 oscillators
    soundEngine.playAnticipation();
    soundEngine.playWin('NONE');        // 0 oscillators
    soundEngine.playWin('WIN');         // 3 notes
    soundEngine.playWin('BIG_WIN');     // 6 notes
    soundEngine.playFreeSpins();        // 5 notes

    expect(createdOscillators).toHaveLength(1 + 1 + 1 + 2 + 1 + 0 + 3 + 6 + 5);
  });

  it('suppresses all audio generation while muted', () => {
    const { MockAudioContext, createdOscillators } = createMockAudioContext();
    Object.defineProperty(globalThis, 'window', {
      value: { AudioContext: MockAudioContext },
      configurable: true,
    });

    soundEngine.setMuted(true);
    expect(soundEngine.isMuted()).toBe(true);

    soundEngine.playClick();
    soundEngine.playSpinStart();
    soundEngine.playReelStop(1, true);
    soundEngine.playWin('EPIC_WIN');
    soundEngine.playFreeSpins();

    expect(createdOscillators).toHaveLength(0);
  });
});
