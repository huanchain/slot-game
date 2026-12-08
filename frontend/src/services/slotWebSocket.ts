import type { ConnectionStatus, WsEnvelope, WsMessageType } from '../types/slot';

export interface SlotWebSocketCallbacks {
  onStatusChange: (status: ConnectionStatus) => void;
  onMessage: (envelope: WsEnvelope) => void;
  onLatency: (latencyMs: number) => void;
}

export function resolveWebSocketUrl(envUrl?: string, locationObj?: Pick<Location, 'protocol' | 'host'>): string {
  if (envUrl && envUrl.trim().length > 0) {
    return envUrl.trim();
  }
  const loc = locationObj ?? (typeof window !== 'undefined' ? window.location : null);
  if (!loc) {
    return 'ws://localhost:8080/ws/slot';
  }
  const wsProto = loc.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${wsProto}//${loc.host}/ws/slot`;
}

/**
 * Resilient bidirectional WebSocket client with auto-reconnect and heartbeat RTT tracking.
 */
export class SlotWebSocketClient {
  private ws: WebSocket | null = null;
  private readonly url: string;
  private readonly callbacks: SlotWebSocketCallbacks;
  private reconnectAttempt = 0;
  private reconnectTimer: number | null = null;
  private heartbeatTimer: number | null = null;
  private manuallyClosed = false;
  private seq = 0;

  constructor(callbacks: SlotWebSocketCallbacks, customUrl?: string) {
    this.callbacks = callbacks;
    this.url = resolveWebSocketUrl(customUrl ?? import.meta.env.VITE_WS_URL);
  }

  public connect(): void {
    this.manuallyClosed = false;
    this.clearTimers();

    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return;
    }

    this.callbacks.onStatusChange(this.reconnectAttempt > 0 ? 'reconnecting' : 'connecting');

    try {
      const socket = new WebSocket(this.url);
      this.ws = socket;

      socket.onopen = () => {
        if (this.ws !== socket) return;
        this.reconnectAttempt = 0;
        this.callbacks.onStatusChange('connected');
        this.startHeartbeat();
      };

      socket.onmessage = (event) => {
        if (this.ws !== socket) return;
        try {
          const envelope = JSON.parse(String(event.data)) as WsEnvelope;
          if (envelope.type === 'PONG') {
            const payload = envelope.payload as { clientTime?: number } | undefined;
            if (typeof payload?.clientTime === 'number' && payload.clientTime > 0) {
              this.callbacks.onLatency(Math.max(1, Date.now() - payload.clientTime));
            }
          }
          this.callbacks.onMessage(envelope);
        } catch {
          // Ignore malformed non-JSON frame
        }
      };

      socket.onclose = () => {
        if (this.ws !== socket) return;
        this.stopHeartbeat();
        this.ws = null;
        if (this.manuallyClosed) {
          this.callbacks.onStatusChange('disconnected');
          return;
        }
        this.scheduleReconnect();
      };

      socket.onerror = () => {
        // Error is followed by onclose which handles backoff reconnect
      };
    } catch {
      this.scheduleReconnect();
    }
  }

  public disconnect(): void {
    this.manuallyClosed = true;
    this.clearTimers();
    if (this.ws) {
      this.ws.close(1000, 'Client disconnect');
      this.ws = null;
    }
    this.callbacks.onStatusChange('disconnected');
  }

  public send<T extends Record<string, unknown>>(type: WsMessageType, payload: T): string | null {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      return null;
    }
    const requestId = `req-${Date.now()}-${++this.seq}`;
    const envelope: WsEnvelope<T> = {
      type,
      requestId,
      payload,
      timestamp: new Date().toISOString(),
    };
    this.ws.send(JSON.stringify(envelope));
    return requestId;
  }

  private startHeartbeat(): void {
    this.stopHeartbeat();
    // Send immediate ping to display live RTT right away, then every 15s
    this.send('PING', { clientTime: Date.now() });
    this.heartbeatTimer = window.setInterval(() => {
      this.send('PING', { clientTime: Date.now() });
    }, 15_000);
  }

  private stopHeartbeat(): void {
    if (this.heartbeatTimer !== null) {
      window.clearInterval(this.heartbeatTimer);
      this.heartbeatTimer = null;
    }
  }

  private scheduleReconnect(): void {
    this.callbacks.onStatusChange('reconnecting');
    const delayMs = Math.min(8000, 1000 * Math.pow(2, this.reconnectAttempt));
    this.reconnectAttempt++;
    this.reconnectTimer = window.setTimeout(() => {
      this.connect();
    }, delayMs);
  }

  private clearTimers(): void {
    this.stopHeartbeat();
    if (this.reconnectTimer !== null) {
      window.clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }
}
