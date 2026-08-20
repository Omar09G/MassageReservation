# 💆 MassageReservation

Sistema completo de **reservación de citas para servicios de masaje** con arquitectura de microservicios
monolíticos (modular), seguridad JWT, mensajería asíncrona, caché, base de datos relacional y NoSQL,
observabilidad completa y CI/CD con Jenkins.

> 🚀 Todo el stack (infraestructura + aplicación + observabilidad + CI) corre con **un solo comando**
> usando Docker/Podman. Este README te guía paso a paso para **replicar el proyecto completo**.

---

## 📑 Tabla de Contenidos

- [Características](#-características)
- [Arquitectura del sistema](#-arquitectura-del-sistema)
- [Stack tecnológico](#-stack-tecnológico)
- [Estructura del repositorio](#-estructura-del-repositorio)
- [Requisitos previos](#-requisitos-previos)
- [Inicio rápido](#-inicio-rápido)
  - [Archivos `.env` de ejemplo](#-archivos-env-de-ejemplo)
  - [Levantar infraestructura](#1-infraestructura-y-observabilidad)
  - [Levantar la aplicación](#2-aplicación-backend--frontend)
  - [Verificación](#3-verificación)
- [Referencia de puertos](#-referencia-de-puertos)
- [Backend (Spring Boot)](#-backend-spring-boot)
- [Frontend (React + Vite)](#-frontend-react--vite)
- [Base de datos](#-base-de-datos)
- [Mensajería (RabbitMQ)](#-mensajería-rabbitmq)
- [Observabilidad](#-observabilidad)
- [Integración continua (Jenkins)](#-integración-continua-jenkins)
- [Pruebas](#-pruebas)
- [Solución de problemas](#-solución-de-problemas-troubleshooting)
- [Despliegue en Kubernetes](#-despliegue-en-kubernetes)
- [Documentación adicional](#-documentación-adicional)

---

## ✨ Características

- **Autenticación y autorización** con **JWT** (acceso 15 min + refresh 7 días), tokens firmados con
  **RSA (pares de llaves)**, refresh/rotación de tokens y **control de sesión en Redis**.
- **RBAC** (Role-Based Access Control) con roles `ADMIN`, `THERAPIST`, `CUSTOMER` y permisos granulares
  por endpoint (annotation-driven).
- **Módulo de reservaciones** completo: disponibilidad de terapeutas, bloqueos de horario, estados de
  reserva, asignación y confirmación.
- **Notificaciones asíncronas** vía **RabbitMQ**: colas para email, SMS, WhatsApp e in-app con
  reintentos (retry) y manejo de mensajes fallidos.
- **Auditoría** de acciones del usuario (log de auditoría + bitácora en MongoDB).
- **Catálogos** dinámicos (tipos de masaje, paquetes, tipos de servicio, ubicaciones).
- **Rate limiting** por IP/usuario.
- **Observabilidad completa**: métricas **Prometheus**, dashboards **Grafana**, logs centralizados
  **Loki/Promtail**, trazas distribuidas **Tempo** (OTLP) y **OpenTelemetry de extremo a extremo**
  (Frontend RUM + Backend + Collector).
- **OpenTelemetry**: SDK JS en el Frontend (propaga `traceparent`), Micrometer Tracing Bridge en el
  Backend y un **OpenTelemetry Collector** central que recibe OTLP de front/back/DB y enruta a
  Tempo, Prometheus y Loki.
- **Trace-ID** en cada request (header `X-Trace-Id`) correlacionado con la traza distribuida W3C.
- **Cobertura de código** con JaCoCo (mínimo 80% de líneas) y calidad de código con Spotless/Google Java Format.
- **Frontend** en React 19 + Vite + TypeScript con Tailwind CSS v4, testing unitario (Vitest + Testing Library)
  y E2E (Playwright).
- **CI/CD** con Jenkins: pipelines declarativas para backend y frontend (build, tests, cobertura,
  imágenes Docker, push y deploy).
- **Contenedores listos para producción**: healthchecks en todos los servicios, política de reinicio,
  límites de recursos y logging estructurado JSON (logstash).

---

## 🏗️ Arquitectura del sistema

```
                        ┌──────────────────────────────────────────────────────────────┐
                        │              massage-reservation-network (bridge)             │
                        │                                                              │
  Usuario  ──► :3000 ──►│  ┌─────────────────┐   /api/ → proxy   ┌──────────────────┐  │
  Browser              │  │  Frontend        │ ─────────────────► │  Backend         │  │
                        │  │  Nginx :80       │  (nginx.conf)      │  Spring Boot :8080│  │
                        │  │  (React build)   │  OTel RUM (JS SDK) └──────┬───┬───┬───┘  │
                        │  │  [OTel browser]  │          │                │   │   │      │
                        │  └────────┬────────┘          │                │   │   │      │
                        │      (host: 3000)             │ OTLP/HTTP 4318 │   │   │      │
                        │            └──────────────────┼────────────────┘   │   │      │
                        │                 ┌─────────────▼─────────────┐      │   │      │
                        │                 │   otel-collector :4317/4318│◄────┘   │      │
                        │                 │  (OTLP gateway — tools)    │        │      │
                        │                 └────┬───────┬────────┬──────┘        │      │
                        │              trazas  │métricas│  logs  │             │      │
                        │                     ▼        ▼       ▼              ▼      ▼
                        │          ┌────────────┐ ┌────────────┐ ┌──────────┐ ┌────────┐
                        │          │  Tempo     │ │ Prometheus │ │   Loki   │ │  DBs   │
                        │          │  :3200/4317│ │  :9090     │ │  :3100   │ │ PG/Mongo│
                        │          └────────────┘ └────────────┘ └──────────┘ │Redis/RMQ│
                        │              ▲                                    └────────┘
                        │              │ Postgres: postgres-exporter :9187
                        │   Jenkins :8088 (build/test/docker/CI) │  Grafana :3001 (P+L+T)
                        └──────────────────────────────────────────────────────────────┘
```

### Flujo de comunicación

1. El **browser** abre el Frontend en `http://localhost:3000` (Nginx sirve el build de React).
2. El Frontend llama a la API con **ruta relativa** `/api/v1/...`; Nginx hace **proxy** a
   `http://backend:8080` (sin reescribir la URI, el backend responde bajo `/api/v1/**`).
3. El **Backend** autentica con **JWT** (valida firma RSA y sesión en Redis) y autoriza por rol/permiso.
4. El Backend persiste datos en **PostgreSQL** (entidades relacionales, schema `massage_reservation`),
   escribe logs/auditoría en **MongoDB** (ReplicaSet `rs0`) y cachea sesiones/limitaciones en **Redis**.
5. Las **notificaciones** se publican en **RabbitMQ** (exchange `massage.notifications.exchange`,
   directo) y se consumen de forma asíncrona con retry.
6. **OpenTelemetry (traza distribuida)**:
   - El **Frontend** (OTel JS SDK) instrumenta `fetch`/`XHR`/`document-load`, inyecta el header
     `traceparent` y exporta por **OTLP/HTTP → 4318** al **otel-collector**.
   - El **Backend** (Micrometer Tracing Bridge OTel) extrae el `traceparent`, crea spans hijos
     (HTTP, JPA/PostgreSQL, Redis, RabbitMQ) y exporta por **OTLP/gRPC → 4317**.
   - El **otel-collector** enruta: **trazas → Tempo**, **métricas → Prometheus** (:8889),
     **logs → Loki**, y scrapea `postgres-exporter` (acceso a la BD).
   - **Prometheus** scrapea también `/actuator/prometheus` y `postgres-exporter` directamente.
   - **Grafana** visualiza con datasources Prometheus + Loki + Tempo (dashboards provisionados).
7. **Jenkins** (host:8088) orquesta build, tests, cobertura, imágenes Docker y despliegue.

### Puertos expuestos al host

| Puerto | Servicio | Uso |
|---|---|---|
| `3000` | Frontend (Nginx) | Aplicación web |
| `8080` | Backend (Spring Boot) | API REST + Actuator |
| `8088` | Jenkins | Interfaz CI/CD |
| `50000` | Jenkins | Agente (JNLP) |
| `5432` | PostgreSQL | Base de datos SQL |
| `27017` | MongoDB primary | Base de datos NoSQL |
| `5672` | RabbitMQ | AMQP (mensajería) |
| `15672` | RabbitMQ Management | UI de administración |
| `6379` | Redis | Caché / sesiones / rate limit |
| `8086` | Redis Commander | UI de Redis |
| `8082` | Mongo Express | UI de MongoDB |
| `9090` | Prometheus | Métricas |
| `3001` | Grafana | Dashboards (login `admin`/`admin`) |
| `3100` | Loki | Logs API |
| `3200` | Tempo | Trazas API |
| `4317` | OTel Collector | OTLP gRPC (backend) |
| `4318` | OTel Collector | OTLP HTTP (frontend/browser) |
| `8889` | OTel Collector | Métricas propias (Prometheus pull) |
| `13133` | OTel Collector | Health check |
| `55679` | OTel Collector | zPages |
| `9187` | postgres-exporter | Métricas de PostgreSQL |

---

## 🧰 Stack tecnológico

| Capa | Tecnología |
|---|---|
| Backend | Java 17 · Spring Boot 3.5.4 · Spring Security + OAuth2 Resource Server · Spring Data JPA · Spring AMQP · Spring Data Redis · Spring Data MongoDB · MapStruct · Lombok · Logstash Logback Encoder |
| Frontend | React 19 · TypeScript · Vite · Tailwind CSS v4 · React Router · React Hook Form + Zod · TanStack Query · Zustand · Axios · Recharts · Sonner · Lucide |
| Base de datos | PostgreSQL 16 · MongoDB 7.0 (ReplicaSet 3 nodos) |
| Mensajería / caché | RabbitMQ 3.13 · Redis 7 |
| Observabilidad | OpenTelemetry (Collector Contrib + SDK JS RUM + Micrometer Tracing OTel) · Prometheus 2.55 · Grafana 11 · Loki 3.2 · Tempo 2.6 · Promtail · postgres-exporter |
| CI/CD | Jenkins 2.568 (lts-jdk21) · Pipeline declarativas · JaCoCo · Spotless · Node 20 + pnpm 9 |
| Contenedores | Docker / Podman 5 · docker-compose / podman-compose · healthchecks · redes bridge |

---

## 📂 Estructura del repositorio

```
MassageReservation/
├── MassageReservationBackend/        # 🖥️ Backend Spring Boot (Gradle)
│   ├── src/main/java/com/massagereservation/backend/
│   │   ├── config/                   #   Configuración: seguridad, CORS, RabbitMQ, Redis, AppProperties
│   │   ├── controller/               #   Controladores REST (API /api/v1/**)
│   │   ├── dto/                      #   DTOs de request/response y mensajes de notificación
│   │   ├── entity/                   #   Entidades JPA (PostgreSQL)
│   │   ├── enums/                    #   Enums del dominio
│   │   ├── event/                    #   Eventos de dominio (auditoría, notificaciones)
│   │   ├── exception/                #   Manejo global de excepciones y errores API
│   │   ├── mapper/                   #   MapStruct mappers (entity ↔ dto)
│   │   ├── messaging/                #   Publicadores/consumidores RabbitMQ (genérico por canal)
│   │   ├── repository/               #   Repositorios Spring Data JPA + MongoDB
│   │   ├── security/                 #   JWT, filtros, permisos, RBAC, sesión de tokens
│   │   ├── service/                  #   Lógica de negocio (auth, catálogos, reservaciones…)
│   │   └── util/                     #   Utilidades (SecurityUtils, etc.)
│   ├── src/main/resources/           #   application.yml, keys/ (PEM JWT), estáticos
│   ├── src/test/java/                #   Tests unitarios/integración (JUnit 5, Testcontainers)
│   ├── build.gradle                  #   Build, dependencias, JaCoCo (≥80%), Spotless
│   ├── settings.gradle               #   Configuración de repositorios y nombre del proyecto
│   ├── Dockerfile                    #   Build multi-stage (build JDK + runtime JRE)
│   └── .env                          #   Variables de entorno (¡no commitees secretos!)
│
├── MassageReservationFrontend/       # 🎨 Frontend React + Vite + TypeScript
│   ├── src/
│   │   ├── api/                      #   Cliente Axios + llamadas a la API
│   │   ├── components/               #   Componentes UI, guards, layout, reservaciones
│   │   ├── hooks/                    #   Custom hooks (+ tests)
│   │   ├── lib/                      #   Utilidades y librerías internas (+ tests)
│   │   ├── pages/                    #   Páginas (auth, dashboard, reservas, usuarios, catálogos…)
│   │   ├── store/                    #   Estado global (Zustand)
│   │   ├── types/                    #   Tipos TypeScript del dominio
│   │   └── test/                     #   Setup de tests
│   ├── e2e/                          #   Tests E2E (Playwright)
│   ├── nginx.conf                    #   Config Nginx (serve + proxy /api → backend:8080)
│   ├── package.json                  #   Dependencias y scripts (pnpm)
│   ├── vite.config.ts                #   Config Vite
│   ├── vitest.config.ts              #   Config Vitest
│   ├── playwright.config.ts          #   Config Playwright
│   ├── Dockerfile                    #   Build multi-stage (node build + nginx runtime)
│   └── .env                          #   Variables VITE_* (build-time)
│
├── DB/                               # 🗄️ Infraestructura y CI
│   ├── docker-compose.yml            #   Infra: postgres, mongo RS, redis, rabbit, observabilidad, jenkins
│   ├── Dockerfile_Jenkins            #   Imagen Jenkins (lts-jdk21 + node + podman)
│   ├── .env                          #   Variables de infraestructura (puertos y credenciales)
│   ├── 00_create_database_postgresql.sql  # Creación de DB + schema
│   ├── 01_schema_postgresql.sql      #   Schema completo (32 tablas)
│   ├── 02_sample_inserts_postgresql.sql  # Datos de ejemplo (catálogos, usuarios)
│   ├── 03_ejemplos.sql               #   Queries de ejemplo
│   ├── docker/                       #   Config RabbitMQ (conf + definitions.json + entrypoint)
│   ├── mongo/                        #   Init ReplicaSet (init-replica.sh/js), keyfile, backup.sh
│   ├── observability/                #   prometheus.yml, promtail.yml, tempo.yml, provisionado Grafana
│   ├── jenkins_data/                 #   Volumen Jenkins (plugins, jobs, toolchains, gradle) — gitignore
│   ├── DBInfraJenkinsfile            #   Pipeline Jenkins para la infra
│   └── jenkins-cli/                  #   jenkins-cli.jar (administración CLI)
│
├── Dockerfile_Backend                # Dockerfile del backend (usado por la pipeline Jenkins)
├── Dockerfile_Frontend               # Dockerfile del frontend (usado por la pipeline Jenkins)
├── MessageReservationDockerCompose.yml  # Compose de la aplicación (backend + frontend)
├── BackendJenkinsfile                # Pipeline declarativa del backend
├── FrontendJenkinsFile               # Pipeline declarativa del frontend
├── .envBackend / .envFrontend        # Copias de referencia de los .env de la app
├── DOCKER_SETUP.md                   # Guía de despliegue Docker/Podman
└── DESPLIEGUE_DOCKER_KUBERNETES.md   # Guía de despliegue + migración a Kubernetes
```

---

## 🔧 Requisitos previos

| Herramienta | Versión mínima | Notas |
|---|---|---|
| Docker **o** Podman | 24 / 4+ | Proyecto validado con Podman 5.8.4 rootless |
| docker-compose / podman-compose | 2.x / 1.6+ | `podman-compose` funciona como proveedor de `podman compose` |
| Java (backend local) | 17 | Solo para desarrollo sin contenedores |
| Node.js + pnpm | 20+ / 9+ | Solo para desarrollo del frontend sin contenedores |
| Git | cualquiera | Clonar el repositorio |

```bash
git clone https://github.com/Omar09G/MassageReservation.git
cd MassageReservation
```

> 🐧 En Fedora/SELinux los volúmenes usan `:Z` y los contenedores `security_opt: label=disable`,
> por lo que **no hace falta configurar nada extra de SELinux**.

---

## 🚀 Inicio rápido

### 📄 Archivos `.env` de ejemplo

Necesitas crear/copiar 3 archivos `.env` (los del repo ya existen como referencia). Ejemplos completos:

#### `DB/.env` (infraestructura)

```bash
# PostgreSQL
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres
POSTGRES_BOOTSTRAP_DB=postgres
POSTGRES_PORT=5432

# MongoDB ReplicaSet
MONGO_USER=reservation
MONGO_PASSWORD=reservation_secret_2026

# RabbitMQ
RABBITMQ_USER=reservation
RABBITMQ_PASSWORD=reservation
RABBITMQ_VHOST=/
RABBITMQ_PORT=5672
RABBITMQ_MGMT_PORT=15672

# Puertos de servicio (los de abajo son los defaults)
REDIS_PORT=6379
REDIS_UI_PORT=8086
PROMETHEUS_PORT=9090
POSTGRES_EXPORTER_PORT=9187
LOKI_PORT=3100
TEMPO_PORT=3200
OTEL_COLLECTOR_PORT=4317
OTEL_HTTP_PORT=4318
OTEL_COLLECTOR_METRICS_PORT=8889
OTEL_COLLECTOR_HEALTH_PORT=13133
OTEL_COLLECTOR_ZPAGES_PORT=55679
GRAFANA_PORT=3001

# Grafana
GRAFANA_ADMIN_USER=admin
GRAFANA_ADMIN_PASSWORD=admin

# Jenkins
JENKINS_HOST_PORT=8088
JENKINS_AGENT_PORT=50000
```

#### `MassageReservationBackend/.env` (backend)

```bash
# ── Servidor ────────────────────────────────
SERVER_PORT=8080

# ── PostgreSQL ──────────────────────────────
# 'postgres' = nombre del servicio en DB/docker-compose.yml
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/massage_reservation
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.postgresql.Driver
SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=10
SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=2
SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT=30000
SPRING_DATASOURCE_HIKARI_IDLE_TIMEOUT=600000

# ── JPA / Hibernate ─────────────────────────
SPRING_JPA_HIBERNATE_DDL_AUTO=validate
SPRING_JPA_SHOW_SQL=false
SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT=org.hibernate.dialect.PostgreSQLDialect
SPRING_JPA_PROPERTIES_HIBERNATE_FORMAT_SQL=false

# ── MongoDB (ReplicaSet rs0) ────────────────
# Debe coincidir con MONGO_USER/MONGO_PASSWORD de DB/.env
SPRING_DATA_MONGODB_URI=mongodb://reservation:reservation_secret_2026@mongodb-primary:27017/?authSource=admin&replicaSet=rs0
SPRING_DATA_MONGODB_DATABASE=massage_reservation

# ── Redis ───────────────────────────────────
SPRING_DATA_REDIS_HOST=redis
SPRING_DATA_REDIS_PORT=6379
SPRING_DATA_REDIS_TIMEOUT=2000ms
SPRING_DATA_REDIS_LETTUCE_POOL_MAX_ACTIVE=8
SPRING_DATA_REDIS_LETTUCE_POOL_MAX_IDLE=8
SPRING_DATA_REDIS_LETTUCE_POOL_MIN_IDLE=0

# ── RabbitMQ ────────────────────────────────
SPRING_RABBITMQ_HOST=rabbitmq
SPRING_RABBITMQ_PORT=5672
SPRING_RABBITMQ_USERNAME=reservation
SPRING_RABBITMQ_PASSWORD=reservation
SPRING_RABBITMQ_VIRTUAL_HOST=/

# ── JWT ─────────────────────────────────────
# Mínimo 256 bits (32 bytes en base64). En desarrollo se autogenera.
JWT_SECRET=dev-only-secret-32-chars-minimum!!

# ── CORS ────────────────────────────────────
CORS_ALLOWED_ORIGINS=http://frontend:80,http://localhost:3000,http://localhost:80

# ── Actuator / Monitoring ───────────────────
MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health,info,prometheus,metrics
MANAGEMENT_ENDPOINT_HEALTH_SHOW_DETAILS=always
MANAGEMENT_METRICS_EXPORT_PROMETHEUS_ENABLED=true

# ── Logging ─────────────────────────────────
LOGGING_LEVEL_ROOT=INFO
LOGGING_LEVEL_COM_MASSAGERESERVATION=DEBUG
LOGGING_PATTERN_CONSOLE=%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n

# ── Spring Profile ──────────────────────────
SPRING_PROFILES_ACTIVE=docker
LOGGING_PROFILE=dev
```

#### `MassageReservationFrontend/.env` (frontend)

```bash
# ── API ─────────────────────────────────────
# En Docker, nginx.conf hace proxy de /api/ → http://backend:8080
# Por eso VITE_API_URL usa ruta relativa
VITE_API_URL=/api/v1
VITE_API_PROXY_TARGET=http://backend:8080

# ── Puerto desarrollo (solo 'vite dev') ─────
VITE_PORT=3000

# ── App info ────────────────────────────────
VITE_APP_NAME=MassageReservation
VITE_APP_VERSION=1.0.0
```

> ⚠️ **IMPORTANTE**: en producción cambia todas las contraseñas. Estos valores son solo de desarrollo.

---

### 1) Infraestructura y observabilidad

Levanta **PostgreSQL, MongoDB ReplicaSet, Redis, RabbitMQ, Prometheus, Grafana, Loki, Tempo,
Promtail, postgres-exporter, Redis Commander, Mongo Express y Jenkins**:

```bash
cd DB

# Construir la imagen de Jenkins (la primera vez, o si modificas Dockerfile_Jenkins):
podman build -f Dockerfile_Jenkins -t localhost/db_jenkins-master:latest .

# Levantar todo (usa --no-build; con --build podman-compose puede colgarse):
podman compose --profile tools up -d --no-build
```

> `--profile tools` incluye las herramientas de observabilidad (Grafana, Prometheus, Loki, Tempo…).
> Si no las quieres, omítelo.

**Espera unos segundos** a que los healthchecks pasen y verifica:

```bash
podman ps --format "{{.Names}} | {{.Status}}" | grep -E "healthy"
```

Deberías ver `healthy` en al menos: `massage-reservation-postgres`, `reservation-redis`,
`reservation-rabbitmq`, `reservation-mongo-primary` y `jenkins-master`.

---

### 2) Aplicación (Backend + Frontend)

> ℹ️ `podman-compose up` **se cuelga** esperando los `depends_on: service_healthy`, por eso la app se
> levanta con `podman run` directo (equivalente exacto al compose, con healthchecks incluidos).

```bash
cd /ruta/MassageReservation

# ── Backend ──
podman run -d \
  --name ReservationBackend \
  --network-alias backend \
  --restart unless-stopped \
  -p 8080:8080 \
  --network massage-reservation-network \
  --security-opt label=disable \
  --userns=keep-id \
  --memory=1024m --cpus=2.0 \
  --env-file MassageReservationBackend/.env \
  --health-cmd="wget -qO- http://localhost:8080/actuator/health | grep -q '\"status\":\"UP\"' || exit 1" \
  --health-interval=30s --health-timeout=10s --health-retries=5 --health-start-period=90s \
  --log-driver k8s-file \
  localhost/massagereservation/backend:latest

# ── Frontend (cuando el backend esté healthy) ──
podman run -d \
  --name ReservationFrontend \
  --network-alias frontend \
  --restart unless-stopped \
  -p 3000:80 \
  --network massage-reservation-network \
  --security-opt label=disable \
  --memory=128m --cpus=0.5 \
  --env-file MassageReservationFrontend/.env \
  --health-cmd="wget -qO- http://127.0.0.1:80/ > /dev/null || exit 1" \
  --health-interval=30s --health-timeout=5s --health-retries=3 --health-start-period=10s \
  --log-driver k8s-file \
  localhost/massagereservation/frontend:latest
```

> 🔑 **`--network-alias backend/frontend` es CLAVE**: nginx resuelve el upstream `backend` al cargar
> su configuración. Sin el alias falla con `host not found in upstream "backend"`.

**Si las imágenes no existen** (otra máquina, o builds de Jenkins no disponibles):

```bash
podman build -f Dockerfile_Backend -t localhost/massagereservation/backend:latest MassageReservationBackend
podman build -f Dockerfile_Frontend -t localhost/massagereservation/frontend:latest MassageReservationFrontend
```

> 🐳 También puedes usar la versión nativa del compose:
> `podman compose -f MessageReservationDockerCompose.yml up -d --no-build`
> (si se cuelga esperando healthchecks, usa los `podman run` de arriba).

---

### 3) Verificación

```bash
# Backend: health de Spring Boot (debe responder {"status":"UP"} con db/rabbit/redis UP)
curl -s http://localhost:8080/actuator/health

# Frontend: la app web responde HTTP 200
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:3000/

# Probar un endpoint público (login) — sin token, el backend responde (400/401 = OK)
curl -s -X POST http://localhost:3000/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@massage.local","password":"wrong"}'
```

> 👤 Los datos de ejemplo (`DB/02_sample_inserts_postgresql.sql`) crean los usuarios
> `admin@massage.local` (ROLE_ADMIN), `cliente@massage.local` (ROLE_CUSTOMER) y
> `masajista@massage.local` (ROLE_THERAPIST); sus contraseñas son los `password_hash` bcrypt que
> define ese script.

Abre en el navegador:

| Servicio | URL |
|---|---|
| **Aplicación web** | http://localhost:3000 |
| API Backend (actuator) | http://localhost:8080/actuator |
| RabbitMQ Management | http://localhost:15672 (`reservation`/`reservation`) |
| Grafana | http://localhost:3001 (`admin`/`admin`) |
| Prometheus | http://localhost:9090 |
| OpenTelemetry Collector | OTLP gRPC :4317 · OTLP HTTP :4318 · health :13133 |
| Jenkins | http://localhost:8088 (`admin`/`MassageAdmin!2026`) |
| Redis Commander | http://localhost:8086 |
| Mongo Express | http://localhost:8082 |

**Validación de OpenTelemetry:**

```bash
# Health del OpenTelemetry Collector
curl -s http://localhost:13133/ 2>/dev/null && echo "collector OK"

# Métricas propias del collector (expuestas a Prometheus)
curl -s http://localhost:8889/metrics | grep -E "otelcol_receiver" | head

# El backend debe exportar trazas OTLP al collector (4317) — ver en logs:
podman logs reservation-otel-collector 2>&1 | grep -iE "span|trace" | tail -20

# Ver el dashboard de Grafana → panel "Trazas recientes" (datasource Tempo)
# Carga el frontend (http://localhost:3000) para generar trazas RUM.
```

---

## 🖥️ Backend (Spring Boot)

- **Paquete base**: `com.massagereservation.backend` · **Grupo Gradle**: `com.massagereservation`
- **Java 17 · Spring Boot 3.5.4** · Build con **Gradle 8** (wrapper incluido).
- **Arquitectura por capas**: `controller → service → repository` con DTOs y MapStruct.

### Endpoints principales (`/api/v1/**`)

| Recurso | Rutas | Descripción |
|---|---|---|
| `POST /api/v1/auth` | `/register`, `/login`, `/refresh`, `/logout`, `/change-password` | Autenticación JWT |
| `GET/PUT/DELETE /api/v1/users` | `/{userId}`, `/{userId}/roles`, `/{userId}/profile/customer`, `/{userId}/profile/therapist` | Gestión de usuarios |
| `GET/POST/PUT/DELETE /api/v1/reservations` | `/`, `/{reservationId}/status`, `/therapists`, `/assigned` | Reservaciones |
| `GET /api/v1/therapists/availability` | `/`, `/{availabilityId}` | Disponibilidad de terapeutas |
| `GET /api/v1/catalogs` | `/massage-types`, `/massage-packages`, `/{type}`, `/{type}/{itemId}` | Catálogos dinámicos |
| `GET /api/v1/notifications` | `/`, `/{notificationId}/read` | Notificaciones del usuario |
| `GET /api/v1/audit` | `/` | Auditoría (admin) |
| `GET /api/v1/reference` | `/` | Datos de referencia |

**Públicos** (sin token): `/api/v1/auth/login`, `/api/v1/auth/register`, `/api/v1/auth/refresh` y `/actuator/**`.
Todo lo demás requiere **JWT Bearer** + permiso por rol.

### Seguridad

- **JWT RSA**: par de llaves PEM (`src/main/resources/keys/*.pem`). Si no existen, se autogeneran en
  arranque (desarrollo). Access token **15 min**, refresh token **7 días**.
- **Control de sesión en Redis**: los tokens activos y el rate limiting viven en Redis (invalida tokens
  en logout/revocación).
- **RBAC**: `SecurityConfig` + `PermissionAuthorityFactory` + `RolePermissionValidator`
  (anotaciones `@HasPermission`/similares por endpoint).
- **Headers de seguridad**: CSP, X-Frame-Options DENY, Referrer-Policy, Permissions-Policy.
- **CORS** configurable vía `CORS_ALLOWED_ORIGINS`.

### Gradle

```bash
cd MassageReservationBackend
./gradlew spotlessApply      # formateo (Google Java Format)
./gradlew compileJava        # compilar
./gradlew test               # tests + reporte JaCoCo
./gradlew jacocoTestReport   # reporte de cobertura (HTML/XML)
./gradlew bootJar            # jar ejecutable
./gradlew bootRun            # ejecutar en local (dev)
```

La verificación de cobertura **JaCoCo exige ≥ 80% de líneas** en el código de negocio
(se excluyen dto/entity/enums/mapper/config). Se ejecuta en `./gradlew check`.

---

## 🎨 Frontend (React + Vite)

- **React 19 · TypeScript · Vite · Tailwind CSS v4 · Zustand · TanStack Query · React Hook Form + Zod**.
- **Scripts** (`MassageReservationFrontend/package.json`):

```bash
cd MassageReservationFrontend
pnpm install            # instalar dependencias
pnpm dev                # desarrollo en http://localhost:3000
pnpm typecheck          # tsc --noEmit
pnpm lint               # ESLint
pnpm test               # Vitest (unit + testing library)
pnpm test:coverage      # cobertura de tests
pnpm build              # typecheck + build de producción (dist/)
pnpm preview            # servir el build
pnpm e2e                # Playwright (E2E)
```

- **Rutas/estructura**: `pages/` (auth, dashboard, users, reservations, availability, catalogs, audit,
  profile), `components/` (layout, guards, ui, reservations), `store/` (Zustand), `api/` (Axios).
- **Proxy de desarrollo**: `vite.config.ts` redirige `/api` → `http://backend:8080`.
- **Producción**: Nginx sirve `dist/` y proxya `/api/` → `backend:8080` (config en `nginx.conf`).

---

## 🗄️ Base de datos

### PostgreSQL 16 (relacional — JPA/Hibernate)

- **Servicio**: `postgres` · **Puerto**: 5432 · **DB**: `massage_reservation` · **Schema**:
  `massage_reservation` · **32 tablas**.
- Inicialización automática al primer arranque (scripts en `DB/`):
  - `00_create_database_postgresql.sql` — crea DB + schema.
  - `01_schema_postgresql.sql` — schema completo (usuarios, roles, catálogos, reservaciones, auditoría…).
  - `02_sample_inserts_postgresql.sql` — datos de ejemplo (catálogos, usuarios, roles, permisos).
- `ddl-auto=validate`: Hibernate valida el schema contra las entidades en cada arranque.

### MongoDB 7.0 (NoSQL — auditoría/logs)

- **ReplicaSet `rs0`** con 3 nodos: `mongodb-primary` (27017), `mongodb-secondary`, `mongodb-arbiter`.
- Autenticación con usuario `reservation` (authSource `admin`), keyfile compartido entre miembros.
- Inicialización idempotente con `DB/mongo/init-replica.sh` + `init-replica.js`.
- Se usa para auditoría y bitácoras del backend (`reservation_logs`), aparte de `massage_reservation`.
- Backup automático de loop con `DB/mongo/backup.sh`.

---

## 📨 Mensajería (RabbitMQ)

- **Exchange directo**: `massage.notifications.exchange` (durable).
- **Colas** (durable, binding directo por nombre):
  - `massage.notifications.email`
  - `massage.notifications.sms`
  - `massage.notifications.whatsapp`
  - `massage.notifications.inapp`
- **Consumidores** en el backend publican/consumen con `Jackson2JsonMessageConverter`.
- **Resiliencia**: retry con backoff exponencial (3 intentos), `requeue-rejected=false` (fallos van a
  dead-letter implícita), `publisher-confirm-type=correlated` y `publisher-returns=true`.
- **Provisioning idempotente**: `DB/docker/rabbitmq-entrypoint.sh` crea/actualiza el usuario
  `reservation` en cada arranque (crucial con volúmenes persistentes). Definitions en
  `DB/docker/rabbitmq-definitions.json`.
- **UI**: http://localhost:15672 (`reservation`/`reservation`).

---

## 📊 Observabilidad

Toda la observabilidad se levanta con el perfil `tools` de `DB/docker-compose.yml`.

| Herramienta | Rol | Config |
|---|---|---|
| **OpenTelemetry Collector** (:4317 gRPC / :4318 HTTP / :8889 métricas) | Gateway OTLP: recibe trazas del frontend (RUM) y backend, scrapea postgres-exporter (BD), exporta a Tempo/Prometheus/Loki | `DB/observability/otel-collector-config.yml` |
| **Prometheus** (:9090) | Métricas del backend (`/actuator/prometheus`) + postgres-exporter + collector (:8889) | `DB/observability/prometheus.yml` (scrape 15s) |
| **Grafana** (:3001) | Dashboards (métricas, logs, trazas OTel/Tempo) | `DB/observability/grafana/provisioning/` (datasources + dashboards) |
| **Loki** (:3100) + **Promtail** | Logs centralizados (drivers `k8s-file` JSON) | `DB/observability/promtail.yml` |
| **Tempo** (:3200) | Backend de trazas (recibe OTLP del collector, ya no expone 4317/4318 al host) | `DB/observability/tempo.yml` |
| **postgres-exporter** (:9187) | Métricas de PostgreSQL (scrapeada por Prometheus y por el collector) | `DB/docker-compose.yml` |

### OpenTelemetry de extremo a extremo

- **Frontend (RUM)**: el SDK JS (`src/lib/telemetry.ts`) instrumenta `document-load`, `fetch` y `XHR`,
  inyecta el header `traceparent` en las peticiones a la API y exporta trazas por **OTLP/HTTP → 4318**
  del collector (configurable con `VITE_OTEL_EXPORTER_OTLP_ENDPOINT`).
- **Backend**: `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp` generan trazas W3C de
  HTTP, JPA (PostgreSQL), Redis y RabbitMQ, y las exportan por **OTLP/gRPC → 4317** del collector
  (`management.otlp.tracing.endpoint`).
- **Collector**: punto único de ingesta con CORS para el navegador, `batch`/`memory_limiter` y
  enrutado: **trazas → Tempo**, **métricas → Prometheus (:8889)**, **logs → Loki**.
- **Correlación**: `TraceIdFilter` del backend usa el `traceId` de Micrometer/OTel (con fallback a UUID)
  para que el header `X-Trace-Id` coincida con la traza distribuida; los logs JSON incluyen
  `traceId`/`spanId` (MDC) → correlación traza ↔ log en Grafana.
- **Dashboard**: `massage-reservation` incluye panels de trazas (Tempo TraceQL), errores de traza,
  trazas del frontend y métricas de ingesta del collector (`otelcol_receiver_*`).
- El backend exporta logs **JSON estructurado** (logstash encoder).
- Acceso: **Grafana http://localhost:3001** (`admin`/`admin`) con datasources Prometheus, Loki y Tempo
  ya configurados y dashboards provisionados.

---

## 🤖 Integración continua (Jenkins)

**Jenkins** corre en `http://localhost:8088` (`admin` / `MassageAdmin!2026`). Imagen custom
`localhost/db_jenkins-master:latest` (base `jenkins/jenkins:lts-jdk21`, core 2.568.2) con:

- **Node 20 + corepack + pnpm 9** (build frontend).
- **JDK 17 toolchain** en `/var/jenkins_home/tools/jdk17` + `gradle.properties` (backend).
- **Podman del host** como engine de Docker (`DOCKER_HOST=unix:///var/run/docker.sock`).

### Pipelines

| Pipeline | Script | Etapas |
|---|---|---|
| `MassageReservation-Backend` | `BackendJenkinsfile` | Checkout → Code Quality (Spotless) → Compile → **Test & Coverage** (JaCoCo ≥80%) → Build JAR → **OpenTelemetry Check** → **Build Docker Image** → Push to Registry (solo `main`) → Deploy (solo `main`) |
| `MassageReservation-Frontend` | `FrontendJenkinsFile` | Checkout → Install (pnpm) → Typecheck → Lint → Unit Tests (Vitest) → Build (Vite) → Build Docker Image (con build-args OTel) → Push (solo `main`) → Deploy (solo `main`) |
| `DBInfraJenkinsfile` | Infra | Checkout → lint compose → build imagen Jenkins → verifica healthcheck del **otel-collector** |

- **SCM**: repositorio GitHub, rama `fix-v2-Mejoras` (o `main`).
- **Credenciales**: `docker-registry-credentials` (username/password) para push de imágenes.
- Los jobs generan imágenes: `localhost/massagereservation/backend:<tag>` y
  `localhost/massagereservation/frontend:<tag>`.
- El perfil `tools` levanta el **OpenTelemetry Collector** con el resto de la observabilidad;
  el deploy del backend verifica que el collector responda (`http://localhost:13133`).

> 💡 En la rama de trabajo las etapas **Push/Deploy se saltan** (condición `env.BRANCH_NAME == 'main'`),
> por eso la app se levanta manualmente (ver [Inicio rápido](#-inicio-rápido)).

---

## 🧪 Pruebas

### Backend (JUnit 5 + Mockito + Testcontainers)

```bash
cd MassageReservationBackend
./gradlew test                    # ejecuta toda la suite
./gradlew jacocoTestReport        # reporte de cobertura en build/reports/jacoco
./gradlew jacocoTestCoverageVerification  # verifica ≥80% (falla si no cumple)
```

### Frontend (Vitest + Testing Library + Playwright)

```bash
cd MassageReservationFrontend
pnpm test                    # unit + integración (jsdom, MSW para mock de API)
pnpm test:coverage           # cobertura
pnpm e2e                     # E2E con Playwright (necesita la app levantada)
```

### Resultados en CI (Jenkins)

- Publicación de reportes **JUnit** (XML), **JaCoCo** (HTML) y **cobertura frontend** con el plugin
  `htmlpublisher` — todo visible en el job dentro de Jenkins.

---

## 🛠️ Solución de problemas (Troubleshooting)

| Síntoma | Causa | Solución |
|---|---|---|
| `podman-compose up` se cuelga | `depends_on: service_healthy` esperando healthchecks | Usar `--no-build` y/o `podman run` directo (sección Inicio rápido) |
| Build Docker falla: `short-name resolution enforced but cannot prompt without a TTY` | Podman host con `short-name-mode=enforcing` y las imágenes base no están en el alias file | Usar `FROM docker.io/library/...` (ya aplicado en el repo) |
| Frontend pipeline falla: `ERR_PNPM_NO_IMPORTER_MANIFEST_FOUND` | `package.json`/`tsconfig.json` no trackeados (el `.gitignore` raíz tiene `*.json`) | `git add -f MassageReservationFrontend/package.json MassageReservationFrontend/tsconfig.json` |
| Backend crash-loop: `The configuration of the pool is sealed once started` | HikariCP: props `auto-commit`/`transaction-isolation`/`pool-name`/`data-source-properties` seteadas sobre pool en marcha | Eliminarlas del bloque `hikari` (ya corregido en el repo) |
| Healthcheck frontend falla | `localhost` resuelve a `::1` (IPv6) pero nginx escucha solo IPv4 | Usar `http://127.0.0.1:80/` en el healthcheck |
| Nginx `[emerg] host not found in upstream "backend"` | El contenedor frontend arrancó sin alias de red | Añadir `--network-alias backend` (o `frontend` según el caso) al contenedor backend |
| Jenkins no carga plugins | Imagen base `lts-jdk17` traía core viejo (2.541.3) | Usar base `lts-jdk21` (core 2.568.2), ya en `DB/Dockerfile_Jenkins` |
| Mongo autenticación falla entre réplicas | Keyfile o nombres de host distintos | Verificar `DB/mongo/mongo-keyfile` (mismo en los 3) y `--replSet rs0` |
| RabbitMQ no aplica usuario con volumen persistente | `RABBITMQ_DEFAULT_USER/PASS` solo se aplican en el primer arranque | El `rabbitmq-entrypoint.sh` del repo lo arregla (idempotente) |
| 403 en `/api/v1/actuator/health` | Actuator no está bajo `/api/v1` | Usar `/actuator/health` (público) |
| No puedo hacer `git push` | Sin credenciales en el CLI | Push manual desde la UI/GitHub Desktop o configurar un SSH key |

---

## ☸️ Despliegue en Kubernetes

La migración completa a Kubernetes está documentada en detalle en
**[`DESPLIEGUE_DOCKER_KUBERNETES.md`](DESPLIEGUE_DOCKER_KUBERNETES.md)**, con manifiestos de ejemplo para:

- **Deployments** de backend y frontend (replicas, probes de liveness/readiness, recursos).
- **Services** ClusterIP + **Ingress** (rutas `/` → frontend, `/api/` → backend).
- **ConfigMaps** y **Secrets** (equivalentes de los `.env`).
- **StatefulSets + PVC** para PostgreSQL, MongoDB RS, Redis y RabbitMQ.
- Equivalencias compose → K8s y comandos de despliegue (`kubectl apply`).

> 💡 Las imágenes son locales (`localhost/...`); para Kubernetes hay que publicarlas en un registry
> (GHCR/Docker Hub) — la pipeline ya incluye el stage **Push to Registry** para `main`.

---

## 📚 Documentación adicional

| Archivo | Contenido |
|---|---|
| [`DOCKER_SETUP.md`](DOCKER_SETUP.md) | Guía de construcción/configuración Docker/Podman del stack |
| [`DESPLIEGUE_DOCKER_KUBERNETES.md`](DESPLIEGUE_DOCKER_KUBERNETES.md) | Cambios aplicados + guía de Kubernetes |
| [`PLAN_OTEL_OBSERVABILIDAD.md`](PLAN_OTEL_OBSERVABILIDAD.md) | Plan de integración OpenTelemetry (pasos, config, diagramas) |
| [`PLAN_MEJORAS.md`](PLAN_MEJORAS.md) / [`PLAN_MEJORAS_REVISADO.md`](PLAN_MEJORAS_REVISADO.md) | Plan de mejoras del proyecto |
| `MassageReservationBackend/IMPLEMENTATION_GUIDE.md` | Guía de implementación del backend |
| `MassageReservationFrontend/PLAN_FRONTEND.md` | Plan del frontend |

---

## 📄 Notas finales

- **Credenciales de desarrollo** (¡cambiar en producción!): Postgres `postgres/postgres`, Mongo
  `reservation/reservation_secret_2026`, RabbitMQ `reservation/reservation`, Grafana `admin/admin`,
  Jenkins `admin/MassageAdmin!2026`.
- El `.gitignore` raíz ignora `*.md` y `*.json` — si deseas versionar este README u otros `.md`/`.json`
  específicos, usa `git add -f <archivo>` o añade excepciones (`!README.md`) al `.gitignore`.

---

<p align="center"><b>MassageReservation</b> · Java 17 · Spring Boot 3.5 · React 19 · PostgreSQL · MongoDB · Redis · RabbitMQ · Jenkins</p>