# LOST SLOT — Deployment & CI/CD Guide

This repository ships ready-to-deploy configurations for **Docker Compose**, **GitHub Actions CI/CD (GHCR)**, **Kubernetes**, and **Cloud PaaS (Render / Railway / Cloud Run)**.

---

## 1. Docker Compose (Recommended Local / VPS Deployment)

Runs both the **Java 21 DDD Backend** and the **ReactJS + Nginx WebSocket Reverse Proxy** with healthchecks and automatic restart.

```bash
cp .env.example .env
docker compose up --build -d
```

- **Game UI:** `http://localhost:3000` (Nginx serves the React SPA and reverse-proxies `/ws/slot` & `/api/*` → `backend:8080`)
- **Backend Health:** `http://localhost:8080/api/health`
- **Backend RTP Spec:** `http://localhost:8080/api/rtp`

Stop services:
```bash
docker compose down
```

---

## 2. GitHub Actions CI/CD (`.github/workflows/ci-cd.yml`)

Every push and pull request to `main` automatically runs:
1. **`backend-ci`:** Enforces DDD domain purity (zero Spring/Jackson/Jakarta imports in `com.lostslot.domain`), runs all **79 JUnit 5 tests** (including RTP verification & WebSocket security tests), and builds the executable Spring Boot JAR.
2. **`frontend-ci`:** Runs **Vitest** unit tests, `tsc --noEmit`, and `vite build`.
3. **`docker-publish`** *(on push to `main`)*: Builds and publishes container images to **GitHub Container Registry (GHCR)**:
   - `ghcr.io/<owner>/lost-slot-backend:latest` (and `:<git-sha>`)
   - `ghcr.io/<owner>/lost-slot-frontend:latest` (and `:<git-sha>`)

---

## 3. Kubernetes Deployment (`deploy/k8s/`)

Manifests included:
- `deploy/k8s/namespace.yaml` — dedicated `lost-slot` namespace
- `deploy/k8s/backend-deployment.yaml` — non-root JVM container with readiness/liveness probes on `/api/health`
- `deploy/k8s/frontend-deployment.yaml` — Nginx SPA + WebSocket proxy configured via `BACKEND_UPSTREAM` env var
- `deploy/k8s/ingress.yaml` — NGINX Ingress with 3600s WebSocket timeouts for `/ws/`, `/api/`, and `/`

```bash
# 1. Update host & ALLOWED_ORIGINS in deploy/k8s/ingress.yaml and backend-deployment.yaml
# 2. Apply manifests
kubectl apply -f deploy/k8s/namespace.yaml
kubectl apply -f deploy/k8s/backend-deployment.yaml
kubectl apply -f deploy/k8s/frontend-deployment.yaml
kubectl apply -f deploy/k8s/ingress.yaml

# 3. Verify pods & rollout
kubectl -n lost-slot get pods,svc,ingress
```

---

## 4. Cloud PaaS (Render / Railway / Vercel + Backend)

### Option A — Render Blueprint (`render.yaml`)
Connect the GitHub repository in Render (**New → Blueprint**) to provision `lost-slot-backend` and `lost-slot-frontend` directly from `render.yaml`.

### Option B — Split Hosting (e.g., Vercel/Netlify Frontend + Render/Railway Backend)
1. Deploy `backend/` as a Docker Web Service (automatically reads `PORT` or `SERVER_PORT`).
   - Set `ALLOWED_ORIGINS=https://your-frontend-domain.com`
2. Deploy `frontend/` with build env var:
   - `VITE_WS_URL=wss://your-backend-domain.com/ws/slot`

---

## 5. Production Scaling Checklist

- **CORS & WebSocket Origin Lockdown:** Always set `ALLOWED_ORIGINS` to your exact HTTPS production domain(s).
- **TLS / WSS:** Terminate TLS at your Ingress / Load Balancer / CDN so browser clients connect over `wss://` (automatically selected by `resolveWebSocketUrl()` when loaded over `https://`).
- **Horizontal Backend Scaling (`replicas > 1`):** Because the default persistence layer uses `InMemorySlotSessionRepository` and `InMemoryJackpotPoolRepository`, keep `replicas: 1` until you implement the domain ports (`SlotSessionRepository`, `JackpotPoolRepository`) backed by **PostgreSQL** and fan out `JACKPOT_UPDATE` / `BIG_WIN_BROADCAST` across pods via **Redis Pub/Sub**.
