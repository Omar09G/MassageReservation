# Build stage
FROM docker.io/library/node:22-alpine AS build
WORKDIR /app
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN corepack enable && pnpm install --frozen-lockfile
ARG VITE_API_URL=/api/v1
ARG VITE_APP_NAME=MassageReservation
ARG VITE_APP_VERSION=1.0.0
ARG VITE_OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318
ARG VITE_OTEL_SERVICE_NAME=massage-reservation-frontend
ARG VITE_OTEL_SAMPLING_PROBABILITY=1.0
ENV VITE_API_URL=${VITE_API_URL}
ENV VITE_APP_NAME=${VITE_APP_NAME}
ENV VITE_APP_VERSION=${VITE_APP_VERSION}
ENV VITE_OTEL_EXPORTER_OTLP_ENDPOINT=${VITE_OTEL_EXPORTER_OTLP_ENDPOINT}
ENV VITE_OTEL_SERVICE_NAME=${VITE_OTEL_SERVICE_NAME}
ENV VITE_OTEL_SAMPLING_PROBABILITY=${VITE_OTEL_SAMPLING_PROBABILITY}
COPY . .
RUN pnpm build

# Serve stage
FROM docker.io/library/nginx:1.27-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1