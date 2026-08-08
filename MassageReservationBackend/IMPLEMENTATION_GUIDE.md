# IMPLEMENTATION GUIDE

## 1. Objetivo

Construir el backend de **Massage Reservation** en **Java + Spring Boot + API REST** tomando como base el DDL de [DB/](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB).

Antes de escribir código, esta guía define la arquitectura, módulos, seguridad, contratos y fases de implementación.

## 2. Alcance funcional

El backend debe cubrir:

- autenticación con **JWT**
- **refresh token**
- reutilización/control de sesión si el usuario inicia en otro dispositivo
- autorización por **ROL** y **PERMISOS**
- validación de acceso con `@PreAuthorize`
- CRUD de usuarios
- CRUD de catálogos
- CRUD de reservaciones
- login
- logout
- register
- cambio de password
- caché de catálogos con **Redis**
- almacenamiento/validación de sesión JWT en **Redis**
- **rate limit** con Redis
- **CORS**
- manejo global de excepciones
- respuesta genérica de API
- notificaciones desacopladas con **RabbitMQ**
- uso consistente de **builder**

## 3. Base de datos fuente

La implementación debe respetar el diseño definido en:

- [00_create_database_postgresql.sql](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB/00_create_database_postgresql.sql:1)
- [01_schema_postgresql.sql](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB/01_schema_postgresql.sql:1)
- [02_sample_inserts_postgresql.sql](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB/02_sample_inserts_postgresql.sql:1)

### Entidades principales a mapear

- `app_user`
- `user_role`
- `role`
- `permission`
- `role_permission`
- `customer_profile`
- `therapist_profile`
- `admin_profile`
- `therapist_location`
- `therapist_booking_policy`
- `therapist_availability`
- `therapist_unavailability`
- `massage_type`
- `massage_package`
- `massage_package_detail`
- `reservation`
- `reservation_status_history`
- `reservation_reschedule_proposal`
- `notification`
- `audit_event`
- catálogos (`*_catalog`)
- `system_setting`

## 4. Stack técnico

- Java 21
- Spring Boot 3.x
- Spring Web
- Spring Security
- Spring Data JPA
- Spring Validation
- PostgreSQL
- Redis
- RabbitMQ
- JWT con llaves **RSA** (`.pem`)
- Lombok (`@Builder`)
- MapStruct para mappers

## 5. Estructura propuesta del proyecto

Como [MassageReservationBackend/](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/MassageReservationBackend) está vacío, la implementación debe iniciar con una estructura limpia:

```text
src/main/java/com/massagereservation/backend
├── config
├── security
│   ├── jwt
│   ├── filter
│   ├── service
│   └── permission
├── controller
├── dto
│   ├── request
│   ├── response
│   └── common
├── entity
├── repository
├── mapper
├── service
│   ├── impl
│   ├── auth
│   ├── reservation
│   ├── catalog
│   ├── notification
│   ├── audit
│   └── cache
├── exception
├── util
├── enums
└── client
```

## 6. Convenciones base

- usar `@Builder` en DTOs y objetos de respuesta
- no exponer entidades JPA directamente en controllers
- toda salida REST debe usar `ApiResponse<T>`
- toda excepción funcional debe ser loggable y pasar por un handler global
- toda validación de seguridad debe ejecutarse en controllers y/o service layer
- usar nombres alineados al DDL

## 7. Seguridad y autenticación

### 7.1 Modelo de acceso

Cada usuario tendrá:

- un tipo de usuario (`ADMINISTRATOR`, `CUSTOMER`, `THERAPIST`)
- uno o varios roles
- permisos asociados al rol

### 7.2 JWT

El JWT debe incluir al menos:

- `sub`: userId
- `email`
- `userType`
- `roles`
- `permissions`
- `sessionId`
- `tokenType`

El JWT será una fuente de identidad y de contexto de autorización, pero no será la única fuente de verdad para roles y permisos sensibles.

### 7.2.1 Validación cruzada JWT vs Base de datos

La autorización debe validarse en dos niveles:

1. validar que el JWT sea auténtico, vigente y no revocado
2. validar que los roles y permisos contenidos en el JWT coincidan con el estado actual en base de datos

Reglas obligatorias:

- el `userId` del JWT debe existir y estar activo en base de datos
- los roles del JWT deben coincidir con los roles vigentes del usuario en base de datos
- los permisos efectivos del JWT deben coincidir con los permisos efectivos derivados de los roles en base de datos
- si existe cualquier diferencia entre JWT y base de datos, la solicitud debe fallar
- la diferencia debe tratarse como incidente de seguridad, no como fallback silencioso

Respuesta esperada ante discrepancia:

- responder con error de autenticación/autorización
- invalidar la sesión/token en Redis cuando aplique
- registrar evento en auditoría y log de seguridad

### 7.3 Refresh token

Se manejarán dos tokens:

- `access token`
- `refresh token`

Ambos firmados con RSA usando archivos `.pem`.

Duraciones obligatorias:

- `access token` / JWT: **24 horas**
- `refresh token`: **2 días**

Estas duraciones deben quedar parametrizadas en configuración YAML y no hardcodeadas en código.

### 7.4 Reutilización/control de sesión

Regla objetivo:

- si el usuario se conecta en otro dispositivo, no generar sesiones huérfanas
- Redis almacenará la sesión activa por usuario
- se podrá:
  - reutilizar token vigente si la política lo permite
  - invalidar el token previo al iniciar nueva sesión

La guía recomienda esta estrategia:

1. generar `sessionId`
2. guardar en Redis:
   - `auth:access:{jti}`
   - `auth:refresh:{jti}`
   - `auth:user-session:{userId}`
3. al hacer login:
   - si existe sesión activa, invalidarla o reusarla según política configurable
4. al hacer logout:
   - invalidar access y refresh token en Redis

## 8. Autorización

### 8.1 Controllers

Todos los endpoints protegidos deben usar `@PreAuthorize`.

Ejemplos esperados de enfoque:

- por rol:
  - `hasRole('ADMIN')`
- por permiso:
  - `hasAuthority('RESERVATIONS.CREATE')`
- combinados:
  - admin global o acceso específico

Además de `@PreAuthorize`, la implementación debe tener una validación de seguridad previa o complementaria que compare contra base de datos los roles y permisos resueltos para el usuario autenticado.

`@PreAuthorize` usará las authorities cargadas en el contexto de seguridad, pero dichas authorities deberán provenir de una autenticación que ya validó consistencia entre JWT y base de datos.

### 8.2 Reglas de negocio mínimas

- **Administrador**
  - puede ver todos los movimientos
  - puede administrar catálogos, usuarios, reservaciones y auditoría
  - solo otro administrador puede crear un usuario administrador
- **Cliente**
  - puede registrarse a sí mismo
  - solo puede ver/modificar sus propias reservaciones y datos permitidos
- **Masajista**
  - solo puede ver sus reservaciones asignadas
  - puede administrar su disponibilidad
  - puede actualizar sus días y horarios de atención
  - puede aprobar, cancelar o proponer cambio de horario

### 8.3 Reglas de creación y administración de usuarios

- el registro público solo puede crear usuarios de tipo `CUSTOMER`
- solo un usuario con `ROLE_ADMIN` puede crear usuarios de tipo `ADMINISTRATOR`
- la creación de usuarios `THERAPIST` debe estar controlada por un administrador
- ningún usuario no administrador puede autoasignarse roles o permisos
- la asignación, revocación o cambio de roles solo la realiza un administrador
- el bloqueo, activación, baja lógica y reactivación de usuarios solo lo realiza un administrador
- cada usuario solo puede consultar o actualizar su propio perfil, salvo `ROLE_ADMIN`
- cualquier cambio de roles o permisos en base de datos debe invalidar sesiones previas del usuario para evitar JWT desactualizados

## 9. Redis

### 9.1 Uso de Redis

Redis se usará para:

- caché de catálogos
- sesión/token JWT
- refresh token
- blacklist o invalidación
- rate limit

### 9.2 Caché de catálogos

Catálogos a cachear:

- `user_type_catalog`
- `user_status_catalog`
- `day_of_week_catalog`
- `service_location_type_catalog`
- `reservation_status_catalog`
- `notification_channel_catalog`
- `notification_status_catalog`
- `massage_category_catalog`

Convención sugerida:

- `catalog:{catalogName}:all`
- `catalog:{catalogName}:{id}`

### 9.3 Expiración sugerida

- catálogos: 6h a 24h
- access token: igual al TTL del JWT
- refresh token: igual al TTL del refresh
- rate limit: ventana corta por endpoint

## 10. Rate limit

Implementar rate limit con Redis para:

- login
- refresh token
- register
- cambio de password
- endpoints sensibles

Claves sugeridas:

- `rate:login:{ip}`
- `rate:login-user:{email}`
- `rate:refresh:{userId}`
- `rate:global:{ip}:{endpoint}`

Política base sugerida:

- login: 5 intentos / 15 min por IP y usuario
- refresh: 10 intentos / 15 min
- register: 3 intentos / hora por IP

## 11. RabbitMQ

RabbitMQ será usado para notificaciones asíncronas:

- reservación creada
- reservación aprobada
- reservación cancelada
- propuesta de cambio de horario
- cambio de password

Diseño sugerido:

- exchange: `massage.notifications.exchange`
- queue:
  - `massage.notifications.email`
  - `massage.notifications.sms`
  - `massage.notifications.whatsapp`
  - `massage.notifications.inapp`

## 12. Respuesta genérica de API

Todas las respuestas deben seguir un contrato homogéneo.

Estructura objetivo:

```json
{
  "success": true,
  "message": "Operacion exitosa",
  "data": {},
  "errors": [],
  "timestamp": "2026-08-06T22:00:00",
  "traceId": "..."
}
```

Clase base objetivo:

- `ApiResponse<T>`

## 13. Excepciones

### 13.1 Globales

Crear un `GlobalExceptionHandler` para:

- validaciones
- acceso denegado
- autenticación inválida
- entidad no encontrada
- reglas de negocio
- errores internos

### 13.2 Reglas

- mensajes externos genéricos
- mensajes internos logueables
- no exponer stack trace al cliente

Excepciones sugeridas:

- `BusinessException`
- `ResourceNotFoundException`
- `UnauthorizedException`
- `ForbiddenException`
- `RateLimitExceededException`
- `InvalidTokenException`

## 14. DTOs y Mappers

Nunca usar entidades como request/response.

### DTOs iniciales

- auth
  - `LoginRequest`
  - `LoginResponse`
  - `RefreshTokenRequest`
  - `RegisterRequest`
  - `ChangePasswordRequest`
- usuarios
  - `UserCreateRequest`
  - `AdminUserCreateRequest`
  - `UserUpdateRequest`
  - `UserResponse`
  - `UserRoleAssignRequest`
  - `UserStatusUpdateRequest`
- catálogos
  - DTOs por catálogo
- reservaciones
  - `ReservationCreateRequest`
  - `ReservationUpdateRequest`
  - `ReservationResponse`
  - `ReservationStatusChangeRequest`
  - `ReservationRescheduleProposalRequest`
- disponibilidad
  - `TherapistAvailabilityRequest`
  - `TherapistAvailabilityResponse`

## 15. Módulos REST a implementar

### 15.1 Auth

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `POST /api/v1/auth/change-password`

### 15.2 Catálogos

- CRUD para catálogos administrables
- lectura pública o protegida según catálogo
- CRUD completo de catálogos globales solo para `ROLE_ADMIN`
- `ROLE_THERAPIST` no puede modificar catálogos globales del sistema
- `ROLE_THERAPIST` sí puede administrar sus propios días y horarios disponibles porque pertenecen a `therapist_booking_policy`, `therapist_availability` y `therapist_unavailability`

### 15.3 Usuarios

- CRUD de usuarios
- perfil propio
- alta de cliente por registro público o por administrador
- alta de masajista solo por administrador
- alta de administrador solo por otro administrador
- actualización de perfil propio
- actualización administrativa de usuarios
- bloqueo, activación y baja lógica
- asignación de roles por admin
- consulta de permisos efectivos

### 15.4 Masajistas

- perfil
- ubicaciones
- política de reservación
- disponibilidad
- bloqueos/no disponibilidad
- actualización de días y horas disponibles por el propio masajista o por administrador

### 15.5 Reservaciones

- crear reservación
- consultar propias
- consultar asignadas
- aprobar
- cancelar
- proponer cambio de horario
- aceptar/rechazar cambio
- historial de estatus

### 15.6 Auditoría

- solo administrador
- consulta paginada y filtrable

### 15.7 Notificaciones

- listar notificaciones propias
- marcar como leídas

## 16. Reglas de negocio clave

### 16.1 Usuarios

- un usuario administrador solo puede ser creado por otro administrador autenticado
- el endpoint de registro público no debe permitir crear usuarios administradores
- el endpoint de registro público no debe permitir autoasignar roles o permisos
- los usuarios cliente pueden ser creados por auto registro
- los usuarios masajista deben ser creados por administrador
- toda alta, cambio de rol, bloqueo o reactivación de usuario debe generar auditoría

### 16.2 Reservación

- el cliente crea la reservación
- el masajista la aprueba, cancela o propone nuevo horario
- si es a domicilio, aplicar cargo porcentual adicional
- la reservación debe respetar:
  - disponibilidad del masajista
  - horario mínimo y máximo
  - bloqueos/no disponibilidad

### 16.3 Catálogos y disponibilidad

- los catálogos globales del sistema solo los administra `ROLE_ADMIN`
- la disponibilidad del masajista puede ser administrada por:
  - el propio `ROLE_THERAPIST` dueño del registro
  - `ROLE_ADMIN`
- un masajista no puede modificar disponibilidad de otro masajista

### 16.4 Visibilidad de datos

- cliente: solo sus registros
- masajista: solo sus registros
- admin: acceso completo

### 16.5 Auditoría

Todo cambio relevante debe registrar:

- actor
- rol
- usuario cliente
- masajista
- reservación
- tabla afectada
- acción
- valores previos/nuevos

## 17. Configuración de llaves JWT

Se deben generar llaves RSA en `src/main/resources/keys/`.

Archivos esperados:

- `jwt-private.pem`
- `jwt-public.pem`
- `refresh-private.pem`
- `refresh-public.pem`

Script esperado:

- `src/main/resources/keys/generate-pem.sh`

Comandos esperados en la implementación:

```bash
openssl genrsa -out jwt-private.pem 2048
openssl rsa -in jwt-private.pem -pubout -out jwt-public.pem
openssl genrsa -out refresh-private.pem 2048
openssl rsa -in refresh-private.pem -pubout -out refresh-public.pem
```

## 18. CORS

Debe configurarse de forma centralizada:

- orígenes permitidos por properties
- métodos permitidos
- headers permitidos
- credenciales si aplica

## 19. Logging

Se requiere logging estructurado para:

- login
- logout
- refresh
- cambios de password
- rate limit
- errores de seguridad
- cambios de reservación

### 19.1 Reglas por ambiente

- en **DEV** el logging debe ser más detallado para facilitar desarrollo y diagnóstico
- en **PROD** el logging debe ser más restringido, menos verboso y enfocado en errores, auditoría y eventos operativos relevantes
- la diferencia entre DEV y PROD debe controlarse por perfiles Spring (`application-dev.yml`, `application-prod.yml`) o configuración equivalente

### 19.2 Logging esperado en DEV

En DEV se permite mayor detalle en:

- entrada y salida de requests
- tiempos de ejecución
- decisiones de autorización
- flujo de autenticación
- rate limit
- consultas funcionales relevantes
- publicación y consumo de eventos

Sin exponer:

- passwords
- tokens completos
- refresh tokens
- secrets
- llaves privadas

### 19.3 Logging esperado en PROD

En PROD el logging debe:

- reducir detalle de debug y trace
- evitar imprimir payloads completos
- evitar logging excesivo por request
- conservar logs de seguridad, auditoría, errores y eventos críticos
- registrar identificadores útiles como `traceId`, `userId`, `sessionId`, `reservationId`

### 19.4 Niveles sugeridos

- DEV:
  - aplicación propia: `DEBUG`
  - seguridad: `DEBUG`
  - framework: `INFO`
- PROD:
  - aplicación propia: `INFO`
  - seguridad: `WARN`
  - framework: `WARN`
  - SQL detallado / bind params: deshabilitado

Nunca loggear:

- passwords
- tokens completos
- secrets

## 20. Configuración externa

Definir en `application.yml` y por variables de entorno los valores sensibles o dependientes del ambiente.

Configuraciones mínimas obligatorias:

- conexión PostgreSQL
- conexión Redis
- conexión RabbitMQ
- expiración de JWT
- expiración de refresh token
- política de sesión única o reutilización
- rate limits
- CORS

### 20.1 Parámetros mínimos en YAML

La implementación debe incluir parámetros centralizados para:

- servidor HTTP
- datasource PostgreSQL
- JPA/Hibernate
- Redis
- RabbitMQ
- seguridad JWT
- seguridad refresh token
- CORS
- rate limit
- logs
- cache TTL
- perfil de ambiente

### 20.2 Valores requeridos

- duración JWT: `24h`
- duración refresh token: `2d`
- zona horaria por defecto de la app: `America/Mexico_City`

### 20.3 Estructura YAML sugerida

```yaml
server:
  port: 8080

spring:
  application:
    name: massage-reservation-backend
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/massage_reservation}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        default_schema: massage_reservation
        jdbc:
          time_zone: America/Mexico_City
    open-in-view: false
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 5s
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USERNAME:guest}
    password: ${RABBITMQ_PASSWORD:guest}

app:
  timezone: America/Mexico_City
  security:
    cors:
      allowed-origins:
        - ${CORS_ALLOWED_ORIGIN:http://localhost:3000}
      allowed-methods:
        - GET
        - POST
        - PUT
        - PATCH
        - DELETE
        - OPTIONS
      allowed-headers:
        - Authorization
        - Content-Type
      exposed-headers:
        - Authorization
      allow-credentials: true
    jwt:
      access-token-expiration: 24h
      refresh-token-expiration: 2d
      access-public-key-path: classpath:keys/jwt-public.pem
      access-private-key-path: classpath:keys/jwt-private.pem
      refresh-public-key-path: classpath:keys/refresh-public.pem
      refresh-private-key-path: classpath:keys/refresh-private.pem
      issuer: massage-reservation
      single-session-per-user: true
      reuse-active-session: false
    rate-limit:
      login:
        max-attempts: 5
        window: 15m
      refresh:
        max-attempts: 10
        window: 15m
      register:
        max-attempts: 3
        window: 1h
    cache:
      catalogs-ttl: 12h

logging:
  level:
    root: INFO
    com.massagereservation.backend: INFO
    org.springframework.security: WARN
```

Y además perfiles por ambiente:

```yaml
# application-dev.yml
logging:
  level:
    root: INFO
    com.massagereservation.backend: DEBUG
    org.springframework.security: DEBUG

# application-prod.yml
logging:
  level:
    root: WARN
    com.massagereservation.backend: INFO
    org.springframework.security: WARN
```

### 20.4 Regla de implementación

- toda configuración operativa debe salir de YAML o variables de entorno
- no dejar URLs, usuarios, passwords, puertos ni expiraciones hardcodeadas
- los valores de seguridad deben mapearse a `@ConfigurationProperties`
- el nivel de log debe cambiar por perfil, con mayor detalle en DEV y menor detalle en PROD
- no agregar mecanismos de bootstrap de administrador para desarrollo como `DevAdminPasswordInitializer`, `AdminBootstrapProperties` o equivalentes
- el arranque del proyecto no debe crear, modificar ni resetear automáticamente usuarios administradores
- los usuarios administradores deben existir por datos controlados de base de datos o ser creados únicamente por otro administrador autorizado

## 21. Compose de infraestructura

Cuando esta guía sea aprobada, el archivo [docker-compose.yml](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB/docker-compose.yml:1) deberá ampliarse para incluir:

- PostgreSQL
- Redis
- RabbitMQ

Objetivo mínimo:

- Redis para caché, rate limit y sesión JWT
- RabbitMQ para colas de notificación

## 22. Orden de implementación recomendado

### Fase 1

- bootstrap Spring Boot
- configuración base
- conexión PostgreSQL
- entidades JPA
- repositories

### Fase 2

- seguridad Spring Security
- JWT RSA
- login/register/refresh/logout/change-password
- Redis para sesión/token

### Fase 3

- CRUD de usuarios
- catálogos
- caché Redis
- DTOs/mappers
- `ApiResponse`
- manejo global de excepciones

### Fase 4

- disponibilidad de masajista
- reservaciones
- validaciones de horario/disponibilidad
- auditoría

### Fase 5

- RabbitMQ
- notificaciones
- rate limiting
- hardening de seguridad

## 23. Criterios de aceptación

La implementación futura debe cumplir:

- autenticación JWT funcional
- refresh token funcional
- roles y permisos dentro del JWT
- validación del JWT en cada request protegida
- `@PreAuthorize` por rol/permiso
- CRUD de usuarios
- restricción para que solo un admin cree administradores
- ausencia de bootstrap automático de administradores en DEV
- CRUD de catálogos
- disponibilidad editable por admin y por el propio masajista
- CRUD de reservaciones
- visibilidad restringida por usuario/masajista/admin
- Redis activo para caché, sesión y rate limit
- RabbitMQ preparado para notificaciones
- respuesta genérica uniforme
- manejo global de errores
- llaves `.pem` generadas desde script

## 24. Estado actual

En este momento **no se debe escribir código fuente** hasta validar esta guía.

Siguiente paso esperado:

1. aprobar o ajustar esta guía
2. después generar la estructura inicial del backend
3. luego ampliar el compose de [DB/](/home/omardev/Documentos/ProyectosPersonales/JAVA/MassageReservation/DB) con Redis y RabbitMQ
