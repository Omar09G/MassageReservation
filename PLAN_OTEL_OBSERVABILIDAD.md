# PLAN — Integración OpenTelemetry en MassageReservation

> Fecha: 2026-08-20 · Rama: `fix-v2-Mejoras`
> Objetivo: Integrar **OpenTelemetry (OTel)** de forma **robusta y escalable** en el **Frontend** y el
> **Backend**, agregar el **OpenTelemetry Collector** al `docker-compose` con acceso a **Frontend,
> Backend y Base de Datos**, actualizar el **dashboard de Grafana**, y **automatizar el proceso con
> Jenkins**.
>
> ⚠️ Este documento se genera **ANTES de aplicar cualquier cambio** (por instrucción explícita) y sirve
> como guía de referencia, diagramas de conexión y registro de configuración.

---

## 1. Situación actual (línea base)

El proyecto ya tiene una base de observabilidad parcial con el perfil `tools` de `DB/docker-compose.yml`:

| Componente | Estado actual | Puerto |
|---|---|---|
| Prometheus | ✅ scrapea `/actuator/prometheus` del backend + `postgres-exporter` | 9090 |
| Grafana | ✅ datasources Prometheus/Loki/Tempo provisionados + dashboard básico | 3001 |
| Loki + Promtail | ✅ logs de contenedores | 3100 |
| Tempo | ✅ recibe OTLP (4317 gRPC / 4318 HTTP) directamente | 3200 |
| postgres-exporter | ✅ métricas de PostgreSQL | 9187 |

**Carencias detectadas:**

1. **No hay OpenTelemetry Collector**: el backend debe hablar con Tempo **directamente**; no existe un
   punto único de ingesta para front/back/DB.
2. **Frontend sin trazas**: el navegador no genera ni propaga `traceparent` → las peticiones del
   navegador no se correlacionan con las trazas del backend.
3. **Backend sin traces OTLP**: usa `micrometer-registry-prometheus` (métricas) pero **no exporta
   trazas**; solo genera un `X-Trace-Id` UUID propio (filtro `TraceIdFilter`) sin propagación W3C.
4. **Dashboard sin sección de trazas**: el dashboard actual (`massage-reservation.json`) solo tiene
   métricas HTTP/JVM/PostgreSQL y logs; no hay panels de `traceID`, `serviceGraph`, `frontend web
   vitals`, ni métricas del Collector.
5. **Jenkins** no despliega/valida el stack OTel (no conoce el collector ni valida la ingesta).

---

## 2. Arquitectura objetivo (con OpenTelemetry)

```
                         massage-reservation-network (bridge)
  ┌────────────────────────────────────────────────────────────────────────────────────┐
  │                                                                                    │
  │  Browser (React SPA)                                                               │
  │   ├─ OTel JS SDK (fetch/xhr/document-load) ──► OTLP/HTTP 4318 ──► otel-collector   │
  │   │        (propaga traceparent)               (CORS: localhost:3000)              │
  │   └─ /api/v1/** ──► Nginx :80 ──► backend :8080                                    │
  │                          ▲                                                            │
  │  Backend (Spring Boot)  │  (extrae traceparent, continúa trace)                    │
  │   ├─ Micrometer Tracing Bridge OTel + OTLP exporter                                │
  │   │        ├─► traces OTLP gRPC 4317 ──► otel-collector                            │
  │   │        └─► métricas /actuator/prometheus ──► Prometheus :9090                  │
  │   └─ JPA/Redis/RabbitMQ/Mongo (spans instrumentados por Micrometer)                │
  │                                                                                    │
  │  otel-collector (NUEVO)                                                            │
  │   ├─ receivers: otlp gRPC 4317 + otlp HTTP 4318 (CORS)                             │
  │   ├─ processors: batch, memory_limiter, resource/attrs                             │
  │   ├─ exporters: otlp/tempo, otlp/prometheus, otlp/loki, debug                      │
  │   ├─ recibe: frontend (HTTP), backend (gRPC), prometheus receiver (self)           │
  │   └─ exporta: trazas→Tempo, métricas→Prometheus, logs→Loki                         │
  │                                                                                    │
  │  Postgres ── postgres-exporter :9187 ──► Prometheus :9090                          │
  │            └─ (opcional) receiver postgresql en collector ──► métricas OTel        │
  │                                                                                    │
  │  Grafana :3001 (datasources Prometheus+Loki+Tempo → panels OTel)                   │
  └────────────────────────────────────────────────────────────────────────────────────┘
```

**Flujo de una petición con traza distribuida:**

1. El navegador carga la SPA → el SDK OTel web crea un **root span** (`document-load`) y span de
   recursos estáticos.
2. Cuando React hace `fetch`/`XHR` a `/api/v1/...`, el instrumento `fetch` inyecta el header
   **`traceparent: 00-<traceID>-<spanID>-01`** y genera un span de cliente HTTP.
3. Nginx proxya la petición al backend; Spring Boot (Micrometer Tracing Bridge OTel) **extrae** el
   `traceparent` y crea el span servidor como **hijo** del span del navegador → la traza es única de
   extremo a extremo.
4. El backend instrumenta JPA (PostgreSQL), Redis, RabbitMQ y MongoDB con spans hijos.
5. Frontend exporta por **OTLP/HTTP → 4318** al collector; backend exporta por **OTLP/gRPC → 4317**.
6. El collector aplica `batch` y enruta: **trazas → Tempo**, **métricas → Prometheus**, **logs → Loki**.
7. Grafana muestra la traza completa (browser + backend + DB) con el datasource Tempo.

---

## 3. Cambios por componente

### 3.1 Backend (`MassageReservationBackend`)

| Archivo | Cambio |
|---|---|
| `build.gradle` | Añadir `io.micrometer:micrometer-tracing-bridge-otel` y `io.opentelemetry:opentelemetry-exporter-otlp` (versiones gestionadas por Spring Boot BOM). |
| `src/main/resources/application.yml` | Bloque `management.tracing` + `management.otlp.tracing.endpoint` (configurable por env), sampling probability 1.0 en dev, propagación W3C. |
| `src/main/resources/logback-spring.xml` | Asegurar MDC con `traceId`/`spanId` (ya incluye `traceId`; añadir `spanId`). |
| `TraceIdFilter` (Java) | Sincronizar `X-Trace-Id` con el `traceId` de OTel/Micrometer cuando exista (fallback al UUID actual) para que header ↔ traza coincidan. |
| `.env` (backend) | Añadir `OTEL_EXPORTER_OTLP_ENDPOINT`, `MANAGEMENT_OTLP_TRACING_ENDPOINT`, `MANAGEMENT_TRACING_SAMPLING_PROBABILITY`. |

**Dependencias nuevas (build.gradle):**

```gradle
implementation 'io.micrometer:micrometer-tracing-bridge-otel'
implementation 'io.opentelemetry:opentelemetry-exporter-otlp'
```

**application.yml:**

```yaml
management:
  tracing:
    sampling:
      probability: ${MANAGEMENT_TRACING_SAMPLING_PROBABILITY:1.0}
  otlp:
    tracing:
      endpoint: ${MANAGEMENT_OTLP_TRACING_ENDPOINT:http://localhost:4317}
      transport: grpc
```

### 3.2 Frontend (`MassageReservationFrontend`)

| Archivo | Cambio |
|---|---|
| `package.json` | Añadir dependencias OTel web: `@opentelemetry/api`, `@opentelemetry/sdk-trace-web`, `@opentelemetry/exporter-trace-otlp-http`, `@opentelemetry/instrumentation-fetch`, `@opentelemetry/instrumentation-xml-http-request`, `@opentelemetry/instrumentation-document-load`, `@opentelemetry/context-zone`, `zone.js`, `@opentelemetry/resources`, `@opentelemetry/semantic-conventions`. |
| `src/lib/telemetry.ts` (NUEVO) | Inicializa `WebTracerProvider`, `BatchSpanProcessor` + `OTLPTraceExporter`, registra instrumentaciones `fetch`/`XHR`/`document-load`, `ZoneContextManager` y `W3CTraceContextPropagator`. Endpoint configurable por `VITE_OTEL_EXPORTER_OTLP_ENDPOINT`. |
| `src/main.tsx` | `import './lib/telemetry'` antes de montar React (single instance). |
| `nginx.conf` | Añadir `location /v1/traces` (proxy al collector `otel-collector:4318`) como alternativa same-origin; o exponer el collector al host y usar CORS. **Decisión:** usar CORS con endpoint del collector expuesto en el host (4318) y `VITE_OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318`. |
| `.env` / `.envFrontend` | Añadir `VITE_OTEL_EXPORTER_OTLP_ENDPOINT`, `VITE_OTEL_SERVICE_NAME`, `VITE_OTEL_SAMPLING_PROBABILITY`. |
| `Dockerfile_Frontend` | Añadir ARG/ENV `VITE_OTEL_EXPORTER_OTLP_ENDPOINT`, `VITE_OTEL_SERVICE_NAME`. |
| `vite.config.ts` | Añadir `/v1/traces` a `server.proxy` (dev) → `http://localhost:4318`. |

### 3.3 Docker Compose (`DB/docker-compose.yml`)

| Archivo | Cambio |
|---|---|
| `DB/docker-compose.yml` | Nuevo servicio `otel-collector` (imagen `otel/opentelemetry-collector-contrib`) bajo perfil `tools`, con puertos 4317/4318/8889, volúmenes de config y network compartida. |
| `DB/observability/otel-collector-config.yml` (NUEVO) | `receivers.otlp` (gRPC+HTTP con CORS), `processors.batch/memory_limiter/resource`, `exporters.otlp/tempo`, `otlp/prometheus`, `otlp/loki`, `debug`, pipelines traces/metrics/logs. |
| `DB/.env` | Añadir `OTEL_COLLECTOR_PORT`, `OTEL_HTTP_PORT` (ya existe 4317/4318 como `OTEL_COLLECTOR_PORT`/`OTEL_HTTP_PORT`), `OTEL_COLLECTOR_METRICS_PORT=8889`. |

**Acceso del collector:**
- FRONTEND: recibe OTLP/HTTP en `:4318` (CORS `http://localhost:3000`).
- BACKEND: recibe OTLP/gRPC en `:4317`.
- BASE DE DATOS: `prometheus-receiver` opcional apuntando a `postgres-exporter:9187` o receiver
  `postgresql` del collector-contrib → métricas de DB exportadas en OTel a Prometheus.
- Mismo network `massage-reservation-network` que frontend/backend/DB.

### 3.4 Grafana

| Archivo | Cambio |
|---|---|
| `DB/observability/grafana/dashboards/massage-reservation.json` | Añadir fila **OpenTelemetry**: panel de trazas (`traceID` por `service.name` desde Tempo), service graph (`${__rate_interval}` / tempo search), web vitals del frontend (`http.client.duration` / `browser.*`), métricas del collector (`otelcol_*`), spans DB (`db.*`). |

### 3.5 Jenkins

| Archivo | Cambio |
|---|---|
| `DB/DBInfraJenkinsfile` | Añadir `otel-collector` al resumen de acceso + etapa de verificación de ingesta (curl a `:4318` health / `:13133`). |
| `DBInfraJenkinsfile` (health) | Verificar `otel-collector` healthy en el stage `Health Verification`. |
| `BackendJenkinsfile` | Inyectar env OTel en el stage Deploy (o documentar). |
| `FrontendJenkinsFile` | Añadir build-args OTel (`VITE_OTEL_EXPORTER_OTLP_ENDPOINT`) en `Build Docker Image`. |
| `README.md` | Documentar el stack OTel, puertos nuevos, dashboard, comandos de prueba. |

---

## 4. Comandos de validación

```bash
# Infra + OTel
cd DB && podman compose --profile tools up -d --no-build

# Verificar collector
curl -s http://localhost:13133/ 2>/dev/null || echo "health_check ext"
podman ps --format "{{.Names}} | {{.Status}}" | grep -E "otel|grafana|tempo|prometheus|loki"

# App
cd .. && podman compose -f MessageReservationDockerCompose.yml up -d --no-build

# Backend trazas OTLP
curl -s http://localhost:8080/actuator/trace? 2>/dev/null | head || curl -s http://localhost:8080/actuator/health

# Frontend carga → genera trazas en el collector
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:3000/

# Logs del collector (deben verse spans entrantes)
podman logs -f otel-collector 2>&1 | grep -iE "traces|span" | head
```

---

## 5. Orden de implementación

1. Crear este plan ✅
2. Backend OTel (build.gradle + application.yml + TraceIdFilter + .env) → `./gradlew spotlessApply compileJava`
3. Frontend OTel (packages + telemetry.ts + main.tsx + nginx + env) → `pnpm install`, `pnpm typecheck`, `pnpm build`
4. Docker Compose + config del collector → `podman compose config --quiet`
5. Grafana dashboard (trazas OTel)
6. Jenkins (pipelines + README)
7. Build imágenes + levantar contenedores + validar flujo OTLP de punta a punta
8. Bajar contenedores → ejecutar con Jenkins → validar
9. Push a GIT

---

## 6. Hallazgos de la implementación (validación real)

> Anotados durante la ejecución local para referencia futura y ajustes del dashboard.

### 6.1 Configuración del collector (otras trampas)

- **NO usar `service_extensions:` como clave raíz.** La forma correcta es mover la lista
  dentro del bloque `service:` → `service.extensions: [health_check, zpages]`.
- **El exporter `loki` NO existe en el collector-contrib 0.158.0.** Se usa
  `otlphttp/loki` con `logs_endpoint: http://loki:3100/otlp/v1/logs` (Loki >= 3.0).
- **No auto-scrapear `0.0.0.0:8889` (el exporter prometheus) con el receiver prometheus.**
  Eso crea un bucle de re-ingestión (las métricas exportadas vuelven a entrar con más
  labels `exported_*` y crecen exponencialmente) hasta saturar la memoria y hacer que el
  backend reciba `data refused due to high memory usage` en OTLP gRPC.
  - Las **self-métricas** del collector viven en el endpoint de telemetría **`:8888`**
    (no en `:8889`). Scrapear `:8888` es correcto y no genera bucles.
  - Prometheus scrapea `otel-collector:8889` (exporter) de forma directa.
- **`namespace: otel` en el exporter prometheus** prefija TODAS las métricas exportadas
  (`otel_go_*`, `otel_pg_*`, etc.). Se eliminó para conservar los nombres originales y
  que las queries del dashboard (`pg_*`, `otelcol_*`) coincidan.
- **El job directo `postgres` en prometheus.yml se eliminó**: el collector ya scrapea
  `postgres-exporter:9187` (acceso a la BD) y lo re-expone en `:8889`. Mantener ambos
  duplicaba las métricas `pg_*`.

### 6.2 Nombres de métricas y labels (dashboard)

| Query original (dashboard) | Real (postgres-exporter / collector 0.158) |
|---|---|
| `otelcol_receiver_accepted_spans` | `otelcol_receiver_accepted_spans_total` |
| `otelcol_receiver_refused_spans` | `otelcol_receiver_refused_spans_total` |
| `pg_stat_database_tup_fetched` | `pg_stat_database_tup_fetched_total` |
| Loki `{container="backend"}` | `{container="ReservationBackend"}` (promtail usa el nombre real del contenedor) |

### 6.3 Backend en pruebas de slice (`@WebMvcTest`)

- `TraceIdFilter` recibía un `Tracer` obligatorio, rompiendo la carga del contexto en
  `@WebMvcTest` (39 tests fallando con `Failed to load ApplicationContext`).
- Solución: cambiar a **`ObjectProvider<Tracer>`** (resuelve `null` si no hay bean) y
  en el test usar `ObjectProvider<Tracer>` mock con `getIfAvailable() → null`.

### 6.4 Healthcheck del collector (imagen distroless/scratch)

- La imagen oficial `otel/opentelemetry-collector-contrib:0.158.0` es **scratch**
  (sin shell, `wget` ni `curl`), por lo que el healthcheck `wget ... :13133` del
  docker-compose **siempre fallaba** (el contenedor quedaba `unhealthy`).
- Solución: `DB/observability/Dockerfile_OtelCollector` — multi-stage que copia
  **`/bin/busybox` + `/lib/ld-musl-x86_64.so.1`** desde `alpine:latest`.
  - ⚠️ `busybox:latest` (glibc) y el busybox de alpine sin loader **fallan** en la
    base scratch (`missing dynamic library`); hay que copiar también el loader musl.
- El healthcheck del compose usa `["CMD", "/bin/busybox", "wget", "-qO-", "..."]`.
- ⚠️ `podman-compose` ignora el `build:` cuando el servicio declara `image:` (usa la
  imagen directa). El `Dockerfile` declara el `HEALTHCHECK`, pero `podman-compose`
  no lo aplica al recrear → el healthcheck se declara **en el compose**, y la imagen
  construida se etiqueta con el mismo nombre que `image:` para que podman la use
  localmente:
  `podman tag localhost/otel-collector:0.158.0 docker.io/otel/opentelemetry-collector-contrib:0.158.0`.
  En Docker real (Jenkins) el `build` sí se respeta.
