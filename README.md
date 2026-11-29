# Murken ERP — ERP Cervecero Reducido

Base modular del ERP cervecero reducido construido desde cero con **Spring Boot 4.2 (Java 25)**, **Vue 3 (TypeScript)**, **PostgreSQL 17**, **OpenSpec** y **4 agentes por rol en Antigravity** configurados sobre **Gemini 4 Neon** (apoyados por un `AGENTS.md` dedicado dentro de cada módulo).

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

## 2. Requisitos y Versiones de la Base

| Componente | Tecnología / Versión | Notas |
| :--- | :--- | :--- |
| **JDK** | Eclipse Temurin `25.0.5.1` (LTS) | Requerido para compilar y ejecutar el backend |
| **Backend** | Spring Boot `4.2.0` (Maven Wrapper) | WebMVC, Data JPA, Validation, Flyway, Actuator |
| **Base de datos (dev)** | PostgreSQL `17` (`postgres:17-alpine`) | Contenedor Docker via `compose.yaml` (`V1__init.sql`, `V2__core_schema.sql`) |
| **Base de datos (test)** | H2 (modo PostgreSQL) | Ejecución rápida de `mvnw test` sin dependencias externas |
| **Node.js / npm** | `v24.16.0` / `11.13.0` | Requerido para el frontend y OpenSpec CLI |
| **Frontend** | Vue `3.5.46` + TypeScript `6.0.3` + Vite `8.4.0` | Pinia `4.1.0`, Vue Router `5.5.3`, Tailwind CSS `4.3.5`, Vitest `4.1.12` |
| **OpenSpec CLI** | `@fission-ai/openspec` `2.2.0` | Specs canónicas en `openspec/specs/<modulo>/spec.md` |
| **Docker** | Docker Desktop / Compose `v5.x` | Para levantar PostgreSQL 17 |

---

## 3. Estructura Modular del Proyecto

```text
murken_def/
├── .agents/agents/             # 4 agentes por rol (Gemini 4 Neon)
├── openspec/
│   ├── config.yaml
│   └── specs/<modulo>/spec.md  # Contrato canónico de cada uno de los 11 módulos
├── backend/src/main/
│   ├── java/com/murken/erp/
│   │   ├── shared/             # CORS, ProblemDetail, /api/health
│   │   └── <modulo>/AGENTS.md  # Reglas locales del módulo (11 módulos)
│   └── resources/db/migration/
│       ├── V1__init.sql
│       └── V2__core_schema.sql # Esquema completo de las 12 tablas de dominio
├── frontend/src/
│   ├── api/                    # Cliente HTTP común (client.ts)
│   └── modules/<modulo>/AGENTS.md # Reglas locales frontend (11 módulos)
├── compose.yaml                # PostgreSQL 17 para desarrollo
├── AGENTS.md                   # Reglas globales, alcance cerrado e invariantes
└── README.md
```

---

## 4. Arranque en Desarrollo

### 1) Base de datos PostgreSQL 17
Asegúrate de tener Docker Desktop iniciado y ejecuta en la raíz:
```powershell
docker compose up -d --wait
```

### 2) Backend (puerto `8080`)
En una terminal en `backend/`:
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
> Si instalaste Temurin JDK 25 en la misma sesión de terminal y `java` aún no está en tu `PATH`, abre una terminal nueva o define `$env:JAVA_HOME` apuntando a `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot`.

### 3) Frontend (puerto `5173` o siguiente libre)
En otra terminal en `frontend/`:
```powershell
cd frontend
npm run dev
```

### URLs de comprobación
- **Frontend**: `http://localhost:5173` *(si el puerto `5173` está ocupado por otro servicio, Vite asigna automáticamente el siguiente puerto libre, visible en la consola de `npm run dev`)*
- **Healthcheck directo del backend**: `http://localhost:8080/api/health`
- **Healthcheck vía proxy Vite (Frontend ↔ Backend)**: `http://localhost:<PUERTO_VITE>/api/health`

---

## 5. Comandos de Verificación y Pruebas

### Backend
```powershell
cd backend
.\mvnw.cmd test
```

### Frontend
```powershell
cd frontend
npm run type-check
npx vitest run
npm run build
```

---

## 6. OpenSpec y Uso de los Agentes

Todos los agentes del proyecto están definidos en `.agents/agents/<nombre>/agent.md` y utilizan siempre **Gemini 4 Neon**, variando únicamente el **nivel de razonamiento** según la complejidad de la tarea, apoyándose en el `AGENTS.md` local de cada módulo y en `openspec/specs/<modulo>/spec.md`:

| Agente | Archivo | Modelo y Razonamiento | Cuándo usarlo |
| :--- | :--- | :--- | :--- |
| **`spec-architect`** | `.agents/agents/spec-architect/agent.md` | **Gemini 4 Neon — High** *(**Extra** en Producción/Kardex/Barriles)* | Refinar specs y cambios en `openspec/` antes de codificar cada módulo. |
| **`backend-dev`** | `.agents/agents/backend-dev/agent.md` | **Gemini 4 Neon — Medium** *(CRUDs)* / **High** *(transacciones críticas)* | Implementar entidades, servicios `@Transactional`, endpoints y tests JUnit/MockMvc del módulo. |
| **`frontend-dev`** | `.agents/agents/frontend-dev/agent.md` | **Gemini 4 Neon — Medium** *(vistas/stores/tests)* / **Low** *(ajustes visuales)* | Implementar vistas Vue, stores Pinia, formularios y tests Vitest dentro de `src/modules/<modulo>/`. |
| **`qa-reviewer`** | `.agents/agents/qa-reviewer/agent.md` | **Gemini 4 Neon — High** | Auditar aislamiento modular, cumplimiento de OpenSpec, pruebas completas y ausencia de alcance excluido. |

### Cómo trabajar módulo por módulo
1. **Revisar contrato**: consulta `openspec/specs/<modulo>/spec.md` y los `AGENTS.md` del módulo.
2. **Abrir cambio en OpenSpec**: usa `spec-architect` si hay ajustes o detalles de implementación para ese módulo (`/openspec-propose "<modulo>"`).
3. **Implementar en paralelo**: delega a `backend-dev` y `frontend-dev` ajustando el nivel de razonamiento de **Gemini 4 Neon** (`/effort low|medium|high|xhigh` o selector de Antigravity).
4. **Verificar y archivar**: pasa por `qa-reviewer` y archiva el cambio en OpenSpec.
