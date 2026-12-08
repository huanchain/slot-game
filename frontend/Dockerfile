# Stage 1: Build React + TypeScript production bundle
FROM node:22-alpine AS builder
WORKDIR /app

ARG VITE_WS_URL=""
ENV VITE_WS_URL=${VITE_WS_URL}

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# Stage 2: Serve SPA & reverse-proxy WebSocket /ws/slot with Nginx
FROM nginx:1.27-alpine AS runtime

# Only substitute BACKEND_UPSTREAM so Nginx variables ($host, $http_upgrade, $uri) remain untouched
ENV BACKEND_UPSTREAM=backend:8080 \
    NGINX_ENVSUBST_FILTER=BACKEND_UPSTREAM

COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
