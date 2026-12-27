# Murken ERP — ERP Cervecero Reducido

Base modular del ERP cervecero reducido construido desde cero con **Spring Boot 4.2.0 (Java 25)**, **Vue 3.5 (TypeScript)**, **PostgreSQL 17**, **OpenSpec** y **5 agentes por rol en Antigravity** configurados sobre **Gemini 4 Neon** (apoyados por un `AGENTS.md` dedicado dentro de cada módulo).

---

## 1. Alcance del Producto (11 Módulos Únicos)

1. **Insumos**: nombre, unidad de medida cerrada (`kg`, `g`, `L`, `mL`, `unidad`) y stock mínimo (saldo inicial `0`).
2. **Cervezas**: catálogo de cervezas a granel medidas en litros (saldo inicial `0`).
3. **Compras**: registrar insumo, cantidad, costo unitario y costo total (aumenta el stock; soporta anulación con movimiento inverso).
4. **Ventas**: registrar venta de cerveza **a granel** (litros) o en **barriles llenos** (`20 L`, `30 L`, `50 L`), guardando precio unitario y total (descuenta stock; soporta anulación).
5. **Recetas**: cerveza, insumos con sus cantidades y litros que rinde.
6. **Producción**: botón «Preparar» desde la receta que descuenta insumos y suma litros de cerveza a granel en una transacción atómica; si falta algún insumo, indica cuál y cuánto falta sin mover stock.
7. **Barriles**: stock global de **barriles llenos** (`20 L`, `30 L`, `50 L`) y embarrilado atómico desde cerveza a granel (con anulación).
8. **Stock**: saldo global único de cada insumo, cerveza a granel y barril lleno.
9. **Kardex / movimientos**: entradas y salidas generadas por compras, ventas, producción y embarrilados (incluidas anulaciones).
10. **Alertas**: aviso activo cuando el saldo de un insumo llega o baja de su mínimo; se resuelve al volver a quedar por encima.
11. **Dashboard**: avisos activos, saldos globales y operaciones recientes.

> **Exclusiones explícitas**: no incluye locales, bodegas, lotes, botellas/latas, barriles vacíos/préstamos a clientes ni órdenes de producción (tampoco como menús secundarios ni rutas ocultas).

---

## 2. Requisitos y Stack Actual

| Componente | Tecnología / Versión | Notas |
| :--- | :--- | :--- |
| **JDK** | Eclipse Temurin `25` (LTS) | Requerido para compilar y ejecutar el backend |
| **Backend** | Spring Boot `4.2.0` (Maven Wrapper) | WebMVC, Data JPA, Validation, Flyway, Actuator, **Spring Security** (HTTP Basic stateless) |
| **Testing Backend** | JUnit 5, H2 (modo PostgreSQL), **ArchUnit `1.5.1`**, **Testcontainers PostgreSQL** | Perfil `-Ppostgres-integration` para pruebas reales contra PostgreSQL 17 |
| **Base de datos (dev)** | PostgreSQL `17` (`postgres:17-alpine`) | Contenedor Docker vía `compose.yaml` (solo `127.0.0.1:5432`) |
| **Migraciones Flyway** | `V1`–`V4` comunes + `V5` PostgreSQL | `V1__init.sql`, `V2__core_schema.sql`, `V3__hardening_alertas_check.sql`, `V4__integridad_indices_y_auditoria.sql`, `V5__unique_nombre_lower.sql` |
| **Node.js / npm** | Node `24` (`^22.18.0 \|\| >=24.12.0`) | Requerido para frontend y OpenSpec CLI |
| **Frontend** | Vue `3.5` + TypeScript `6` + Vite `8` | Pinia `4`, Vue Router `5`, Tailwind CSS `4`, **`lucide-vue-next` `1.0`**, Vitest `4` |
| **OpenSpec CLI** | `@fission-ai/openspec` | Specs canónicas en `openspec/specs/` y cambios archivados en `openspec/changes/archive/` |
| **Docker** | Docker Engine / Compose | PostgreSQL local y `Dockerfile`s multi-stage para backend y frontend |

---

## 3. Estructura Modular del Proyecto

```text
murken_def/
├── .agents/
│   ├── hooks.json                      # Guards PreToolUse y Stop
│   ├── scripts/
│   │   ├── erp_guard.py                # Validación de alcance y reglas del ERP
│   │   └── erp_stop_gate.py            # Verificación de cierre
│   └── agents/                         # 5 agentes por rol (Gemini 4 Neon)
├── .githooks/
│   └── pre-commit                      # Hook local de Gitflow / higiene
├── .github/workflows/
│   └── ci.yml                          # CI: backend (H2 + ArchUnit), PostgreSQL 17 y frontend
├── openspec/
│   ├── config.yaml
│   ├── specs/<modulo>/spec.md          # Contrato canónico de los 11 módulos
│   └── changes/archive/                # Cambios 01–16 sincronizados y archivados
├── backend/
│   ├── Dockerfile                      # Multi-stage (JDK 25 build → JRE 25 runtime no-root)
│   ├── .dockerignore
│   └── src/main/
│       ├── java/com/murken/erp/
│       │   ├── shared/                 # SecurityConfig, CorsConfig, ProblemDetail, paginación, /api/health
│       │   └── <modulo>/AGENTS.md      # Reglas locales del módulo (11 módulos)
│       └── resources/
│           ├── application.yml
│           ├── application-local.yml   # Defaults exclusivos de desarrollo local
│           ├── db/migration/           # V1..V4 (compatibles PostgreSQL 17 y H2)
│           └── db/migration-postgres/  # V5__unique_nombre_lower.sql (exclusiva PostgreSQL)
├── frontend/
│   ├── Dockerfile                      # Multi-stage (Node 24 build → Nginx 1.27 ligero)
│   ├── nginx.conf                      # SPA fallback + reverse proxy /api/ → backend:8080
│   ├── .dockerignore
│   └── src/
│       ├── api/                        # Cliente HTTP común (client.ts)
│       └── modules/<modulo>/AGENTS.md  # Reglas locales frontend (11 módulos)
├── .env.example                        # Plantilla documentada de variables de entorno
├── compose.yaml                        # PostgreSQL 17 en 127.0.0.1:5432
├── AGENTS.md                           # Reglas globales, alcance cerrado e invariantes
└── README.md
```

---

## 4. Variables de Entorno y Perfiles

Copia la plantilla para desarrollo local (nunca commitees `.env`):

```powershell
Copy-Item .env.example .env
```

- **Desarrollo local (`SPRING_PROFILES_ACTIVE=local`)**: `application-local.yml` aporta defaults para `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_AUTH_USER` y `APP_AUTH_PASSWORD`.
- **Producción (sin perfil `local`)**: `DB_PASSWORD`, `APP_AUTH_USER` y `APP_AUTH_PASSWORD` son **obligatorias** (Spring Boot falla al iniciar si faltan o están vacías). Configura además `CORS_ALLOWED_ORIGINS` con los orígenes exactos del frontend.
- **Seguridad API**: `SecurityConfig` protege `/api/**` con **Spring Security HTTP Basic stateless** (solo `/api/health`, `/actuator/health` y `/error` son públicos).
- **Base de datos en Docker**: `compose.yaml` lee `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` y `POSTGRES_PORT` desde `.env` y expone PostgreSQL únicamente en `127.0.0.1:5432` (loopback).

---

## 5. Arranque en Desarrollo

### 1) Base de datos PostgreSQL 17
Con Docker Desktop iniciado, desde la raíz de `murken_def/`:
```powershell
docker compose up -d --wait
```

### 2) Backend (puerto `8080`)
En una terminal en `backend/`:
```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

### 3) Frontend (puerto `5173` o siguiente libre)
En otra terminal en `frontend/`:
```powershell
cd frontend
npm run dev
```

### URLs de comprobación
- **Frontend**: `http://localhost:5173` *(si el puerto `5173` está ocupado, Vite asigna el siguiente libre)*
- **Healthcheck directo del backend**: `http://localhost:8080/api/health`
- **Healthcheck vía proxy Vite (Frontend ↔ Backend)**: `http://localhost:<PUERTO_VITE>/api/health`

---

## 6. Comandos de Verificación y Pruebas

### Backend (suite rápida H2 + ArchUnit)
```powershell
cd backend
.\mvnw.cmd test
```

### Backend (suite de integración PostgreSQL 17)
Usa Testcontainers (`postgres:17-alpine`) automáticamente si no se define `PG_TEST_URL`, o se conecta a un PostgreSQL externo configurado mediante `PG_TEST_URL`, `PG_TEST_USER` y `PG_TEST_PASSWORD`. Por seguridad, la suite aborta si `current_database()` es `murken_erp`.
```powershell
cd backend
.\mvnw.cmd test -Ppostgres-integration
```

### Frontend
```powershell
cd frontend
npm run type-check
npx vitest run
npm run build
```

---

## 7. CI/CD y Empaquetado Docker

### GitHub Actions (`.github/workflows/ci.yml`)
Se ejecuta automáticamente en `push` y `pull_request` hacia `develop` y `main`:
- **`backend`**: JDK 25 (Temurin) + cache Maven → `./mvnw -B test`.
- **`backend-postgres`**: service container `postgres:17-alpine` (`murken_erp_test`) → `./mvnw -B test -Ppostgres-integration`.
- **`frontend`**: Node 24 + cache npm → `npm ci && npm run type-check && npx vitest run && npm run build`.

### Imágenes Docker multi-stage
```powershell
# Backend (JRE 25 Alpine, usuario no-root)
docker build -t murken-erp-backend ./backend

# Frontend (build Vite + Nginx 1.27 Alpine con proxy /api/)
docker build -t murken-erp-frontend ./frontend
```

---

## 8. Gitflow, Hooks `.agents` y OpenSpec

### Flujo Gitflow obligatorio
- Prohibido commitear o pushear directamente a `main` o `master`.
- `develop` es la rama de integración.
- Todo trabajo se realiza en ramas creadas desde `develop`: `feature/<nombre>`, `fix/<nombre>`, `chore/<nombre>`, `release/<version>`. Solo `hotfix/<nombre>` nace desde `main`.

### Guardrails locales
- **`.agents/hooks.json`**: ejecuta `scripts/erp_guard.py` en `PreToolUse` (`write_file|edit_file`) y `scripts/erp_stop_gate.py` en `Stop`.
- **`.githooks/pre-commit`**: valida higiene antes de confirmar commits.

### Agentes del proyecto (`.agents/agents/`)
Todos usan **Gemini 4 Neon** ajustando el nivel de razonamiento según complejidad:

| Agente | Archivo | Modelo y Razonamiento | Cuándo usarlo |
| :--- | :--- | :--- | :--- |
| **`spec-architect`** | `.agents/agents/spec-architect/agent.md` | **Gemini 4 Neon — High** *(**Extra** en Producción/Kardex/Barriles)* | Refinar specs y cambios en `openspec/` antes de codificar cada módulo. |
| **`db-architect`** | `.agents/agents/db-architect/agent.md` | **Gemini 4 Neon — High** | Diseñar migraciones Flyway, índices FK, constraints y compatibilidad PostgreSQL 17 / H2. |
| **`backend-dev`** | `.agents/agents/backend-dev/agent.md` | **Gemini 4 Neon — Medium** *(CRUDs)* / **High** *(transacciones críticas)* | Implementar entidades, servicios `@Transactional`, endpoints y tests JUnit/MockMvc. |
| **`frontend-dev`** | `.agents/agents/frontend-dev/agent.md` | **Gemini 4 Neon — Medium** *(vistas/stores/tests)* / **Low** *(ajustes visuales)* | Implementar vistas Vue, stores Pinia, formularios y tests Vitest. |
| **`qa-reviewer`** | `.agents/agents/qa-reviewer/agent.md` | **Gemini 4 Neon — High** | Auditar aislamiento modular, cumplimiento de OpenSpec, pruebas y ausencia de alcance excluido. |

### Estado de `openspec/`
- `openspec/specs/<modulo>/spec.md`: contratos canónicos vigentes de los 11 módulos.
- `openspec/changes/archive/`: cambios `01` al `16` implementados, sincronizados y archivados (0 pendientes).
