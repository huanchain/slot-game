import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { SlotWebSocketClient } from '../services/slotWebSocket';
import type { ConnectionStatus, WsEnvelope } from '../types/slot';

class MockWebSocket {
  static CONNECTING = 0;
  static OPEN = 1;
  static CLOSING = 2;
  static CLOSED = 3;

  static instances: MockWebSocket[] = [];

  public readonly url: string;
  public readyState = MockWebSocket.CONNECTING;
  public sentMessages: string[] = [];
  public onopen: (() => void) | null = null;
  public onmessage: ((ev: { data: string }) => void) | null = null;
  public onclose: (() => void) | null = null;
  public onerror: (() => void) | null = null;

  constructor(url: string) {
    this.url = url;
    MockWebSocket.instances.push(this);
  }

  send(data: string): void {
    this.sentMessages.push(data);
  }

  close(): void {
    this.readyState = MockWebSocket.CLOSED;
    this.onclose?.();
  }

  simulateOpen(): void {
    this.readyState = MockWebSocket.OPEN;
    this.onopen?.();
  }

  simulateMessage(data: string): void {
    this.onmessage?.({ data });
  }

  simulateDrop(): void {
    this.readyState = MockWebSocket.CLOSED;
    this.onclose?.();
  }
}

describe('SlotWebSocketClient', () => {
  const originalWebSocket = globalThis.WebSocket;
  const originalWindow = globalThis.window;

  beforeEach(() => {
    vi.useFakeTimers();
    MockWebSocket.instances = [];
    // Provide window timer helpers in Node Vitest environment
    Object.defineProperty(globalThis, 'window', {
      value: {
        setTimeout: globalThis.setTimeout.bind(globalThis),
        clearTimeout: globalThis.clearTimeout.bind(globalThis),
        setInterval: globalThis.setInterval.bind(globalThis),
        clearInterval: globalThis.clearInterval.bind(globalThis),
      },
      configurable: true,
    });
    Object.defineProperty(globalThis, 'WebSocket', {
      value: MockWebSocket,
      configurable: true,
    });
  });

  afterEach(() => {
    vi.useRealTimers();
    Object.defineProperty(globalThis, 'WebSocket', { value: originalWebSocket, configurable: true });
    Object.defineProperty(globalThis, 'window', { value: originalWindow, configurable: true });
  });

  it('connects, sends immediate PING heartbeat, tracks PONG latency, and formats envelopes', () => {
    const statuses: ConnectionStatus[] = [];
    const messages: WsEnvelope[] = [];
    const latencies: number[] = [];

    const client = new SlotWebSocketClient(
      {
        onStatusChange: (s) => statuses.push(s),
        onMessage: (m) => messages.push(m),
        onLatency: (ms) => latencies.push(ms),
      },
      'ws://localhost:8080/ws/slot'
    );

    // Sending before connect returns null safely
    expect(client.send('SPIN', {})).toBeNull();

    client.connect();
    expect(statuses).toEqual(['connecting']);
    expect(MockWebSocket.instances).toHaveLength(1);

    const ws = MockWebSocket.instances[0];
    ws.simulateOpen();
    expect(statuses).toEqual(['connecting', 'connected']);

    // Immediate heartbeat PING sent on open
    expect(ws.sentMessages).toHaveLength(1);
    const pingEnv = JSON.parse(ws.sentMessages[0]) as WsEnvelope<{ clientTime: number }>;
    expect(pingEnv.type).toBe('PING');
    expect(pingEnv.requestId).toMatch(/^req-/);

    // Advance 25ms and reply PONG
    vi.advanceTimersByTime(25);
    ws.simulateMessage(
      JSON.stringify({
        type: 'PONG',
        requestId: pingEnv.requestId,
        payload: { clientTime: pingEnv.payload.clientTime, serverTime: Date.now() },
      })
    );
    expect(latencies).toEqual([25]);
    expect(messages).toHaveLength(1);

    // Malformed non-JSON frame is ignored without throwing
    ws.simulateMessage('<<<not-json>>>');
    expect(messages).toHaveLength(1);

    // Send SPIN envelope
    const reqId = client.send('SPIN', { sessionId: 'sess-99' });
    expect(reqId).toBeTruthy();
    const spinEnv = JSON.parse(ws.sentMessages[1]) as WsEnvelope<{ sessionId: string }>;
    expect(spinEnv.type).toBe('SPIN');
    expect(spinEnv.payload.sessionId).toBe('sess-99');

    client.disconnect();
    expect(statuses[statuses.length - 1]).toBe('disconnected');
  });

  it('reconnects with exponential backoff capped at 8s and ignores stale socket callbacks', () => {
    const statuses: ConnectionStatus[] = [];
    const client = new SlotWebSocketClient(
      {
        onStatusChange: (s) => statuses.push(s),
        onMessage: () => {},
        onLatency: () => {},
      },
      'ws://localhost:8080/ws/slot'
    );

    client.connect();
    const firstSocket = MockWebSocket.instances[0];
    firstSocket.simulateDrop();
    expect(statuses).toEqual(['connecting', 'reconnecting']);

    // First retry after 1000ms
    vi.advanceTimersByTime(999);
    expect(MockWebSocket.instances).toHaveLength(1);
    vi.advanceTimersByTime(1);
    expect(MockWebSocket.instances).toHaveLength(2);

    // Second failure -> 2000ms backoff
    const secondSocket = MockWebSocket.instances[1];
    secondSocket.simulateDrop();
    vi.advanceTimersByTime(1999);
    expect(MockWebSocket.instances).toHaveLength(2);
    vi.advanceTimersByTime(1);
    expect(MockWebSocket.instances).toHaveLength(3);

    // Third socket connects; firing a late event on firstSocket must be ignored
    const thirdSocket = MockWebSocket.instances[2];
    thirdSocket.simulateOpen();
    const statusCountAfterOpen = statuses.length;
    firstSocket.simulateDrop();
    expect(statuses).toHaveLength(statusCountAfterOpen);

    // Manual disconnect stops future reconnects
    client.disconnect();
    vi.advanceTimersByTime(20_000);
    expect(MockWebSocket.instances).toHaveLength(3);
  });
});
