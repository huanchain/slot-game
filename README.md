# LOST SLOT — Full-Stack Slot Machine Game

A real-time, server-authoritative **5×3, 20-Payline Slot Game** built with a **ReactJS** frontend, a **Java 21 Domain-Driven Design (DDD)** backend, and bidirectional **WebSocket** communication.

## Visual Design Reference

![Lost Slot UI Design](docs/lost-slot-design.jpg)

> Design reference: [Lost Slot on Behance](https://www.behance.net/gallery/258613897/Lost-Slot-?tracking_source=search_projects|slot&l=6)  
> Full Math Model & PAR Sheet: **[docs/RTP.md](docs/RTP.md)** (**97.19% Certified RTP** across 1,000,000 simulated rounds, `GET /api/rtp`)  
> Deployment & CI/CD Guide: **[docs/DEPLOYMENT.md](docs/DEPLOYMENT.md)** (Docker Compose, GitHub Actions GHCR, Kubernetes, Render Blueprint)

---

## Architecture Overview

```text
┌─────────────────────────────────────────────┐
│        Frontend (React 19 + Vite + TS)      │
│  • Custom SVG Symbols & Temple Cabinet UI   │
│  • Staggered Reel Choreography & Paylines   │
│  • HTML5 Canvas Celebrations & Web Audio FX │
│  • Resilient SlotWebSocketClient + RTT Ping │
└──────────────────────┬──────────────────────┘
                       │  WebSocket (JSON Envelope)
                       │  ws://localhost:8080/ws/slot
┌──────────────────────▼──────────────────────┐
│      Backend (Java 21 + Spring Boot DDD)    │
│                                             │
│  interfaces/                                │
│    ├── websocket/ SlotWebSocketHandler,     │
│    │              WebSocketBroadcaster,     │
│    │              DomainEventWebSocketListener
│    └── rest/      GameInfoController        │
│                                             │
│  application/                               │
│    ├── command/   InitSession, ExecuteSpin, │
│    │              UpdateBet, DepositFunds   │
│    ├── dto/       SessionStateView,         │
│    │              SpinResultView, Paytable  │
│    └── service/   SlotGameApplicationService│
│                                             │
│  domain/          (Pure Java — Zero Spring) │
│    ├── model/                               │
│    │   ├── aggregate/  SlotSession,         │
│    │   │               JackpotPool          │
│    │   ├── entity/     SpinRecord           │
│    │   └── valueobject/ Money, BetAmount,   │
│    │       GridMatrix, SymbolType,          │
│    │       PaylineDefinition, SpinOutcome   │
│    ├── service/   SlotEngineService,        │
│    │              ReelStripConfig           │
│    ├── event/     DomainEvent (sealed)      │
│    └── port/      Repositories, RandomSource│
│                                             │
│  infrastructure/                            │
│    ├── persistence/ In-Memory Repositories  │
│    ├── random/      SecureRandomSource      │
│    ├── event/       SpringDomainEventPub    │
│    └── config/      DomainWiringConfig      │
└─────────────────────────────────────────────┘
```

---

## Game Features

- **5×3 Reel Grid & 20 Active Paylines**: Evaluated left-to-right on the server with visual glowing payline paths and lit cabinet badges (`1–20`).
- **10 Custom Bespoke SVG Symbols**:
  - **WILD** (*Lost Relic Compass*): Substitutes for all non-Scatter symbols and pays the higher of pure-Wild or substituted line payouts.
  - **SCATTER** (*Ancient Temple Portal*): 3, 4, or 5 anywhere trigger **8, 12, or 15 Free Spins** + scatter payouts (`2×`, `10×`, `50×` total bet).
  - **High Symbols**: Relic Explorer, Lost Golden Idol, Sunken Treasure Chest, Sun Scarab Amulet.
  - **Low Symbols**: Carved Stone Runes (`A`, `K`, `Q`, `J`).
- **Free Spins & Escalating Relic Multiplier**: Starts at `2×` (`3×` for 5 Scatters) and increments by `+1×` on every winning Free Spin up to `5×`.
- **Live Progressive Jackpots (`MINI`, `MINOR`, `MAJOR`, `GRAND`)**: Funded on every paid spin and broadcast live over WebSocket to all connected players (`JACKPOT_UPDATE`), plus Mystery Jackpot & 5-Wild Jackpot triggers.
- **Interactive Casino Polish**:
  - Scatter anticipation tension halo & sound when 2 Scatters land early
  - Quick-stop (`STOP` / `Spacebar`), **Turbo Mode**, and **Autoplay** (`10 / 25 / 50 / ∞`)
  - Procedural **Web Audio API** sound effects with mute toggle
  - Live **Paytable & 20-Payline Viewer** loaded over WebSocket + **Session Spin History Ledger**

---

## WebSocket Protocol (`/ws/slot`)

All frames share a typed JSON envelope:

```json
{
  "type": "SPIN",
  "requestId": "req-1733600000-1",
  "payload": {},
  "timestamp": "2026-12-08T16:00:00Z"
}
```

### Client → Server
| Type | Payload | Response |
| --- | --- | --- |
| `SESSION_INIT` | `{ sessionId?, playerName? }` | `SESSION_STATE` |
| `SPIN` | `{ sessionId? }` | `SPIN_RESULT` (+ broadcast `JACKPOT_UPDATE`) |
| `SET_BET` | `{ sessionId?, betAmount }` | `SESSION_STATE` |
| `DEPOSIT` | `{ sessionId?, amount }` | `SESSION_STATE` |
| `GET_PAYTABLE` | `{}` | `PAYTABLE` |
| `GET_RTP` | `{}` | `RTP_SPEC` |
| `GET_STATE` | `{ sessionId? }` | `SESSION_STATE` |
| `PING` | `{ clientTime }` | `PONG` |

### Server → Client Broadcasts & Errors
- `JACKPOT_UPDATE`: Live progressive jackpot pool values pushed on connect and after spins.
- `BIG_WIN_BROADCAST`: Live casino ticker alert on `BIG_WIN`, `MEGA_WIN`, `EPIC_WIN`, or `JACKPOT`.
- `ERROR`: Structured domain error `{ code, message }` (e.g., `INSUFFICIENT_BALANCE`, `INVALID_BET`).

---

## Getting Started

### Prerequisites
- **Java 21+** and **Maven 3.9+**
- **Node.js 20+** and **npm 10+**

### One-Command Full-Stack Start (FE + BE via WebSocket Proxy)
```bash
./start-dev.sh
```
Open **http://localhost:5173** — all gameplay, live jackpots, paytable, and RTP spec stream over WebSocket (`/ws/slot`).

### Manual Startup (Two Terminals)

#### 1. Start the Java DDD Backend (port `8080`)
```bash
cd backend
mvn spring-boot:run
```
Health check: `GET http://localhost:8080/api/health`  
RTP / PAR Sheet API: `GET http://localhost:8080/api/rtp`  
WebSocket endpoint: `ws://localhost:8080/ws/slot`

### 2. Start the ReactJS Frontend (port `5173`)
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173** in your browser. Vite automatically proxies `/ws/slot` and `/api` to `localhost:8080` (override with `VITE_WS_URL` if deploying separately).

### Docker Compose (Production-Style Local Stack)
```bash
cp .env.example .env
docker compose up --build -d
```
Open **http://localhost:3000** — see **[docs/DEPLOYMENT.md](docs/DEPLOYMENT.md)** for GitHub Actions CI/CD, Kubernetes (`deploy/k8s/`), and Render (`render.yaml`) instructions.

---

## Running Tests

### Backend (JUnit 5 Domain Unit Tests + Live WebSocket Integration Test)
```bash
cd backend
mvn test
```

### Frontend (Vitest + TypeScript / Vite Build)
```bash
cd frontend
npm test
npm run build
```
