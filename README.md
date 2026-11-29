# Murken ERP — ERP Cervecero Reducido

Base inicial del ERP cervecero reducido construido desde cero con **Spring Boot 4.2 (Java 25)**, **Vue 3 (TypeScript)**, **PostgreSQL 17**, **OpenSpec** y un equipo de **4 agentes en Antigravity** configurados sobre **Gemini 4 Neon**.

---

## 1. Alcance del Producto (10 Módulos Únicos)

1. **Insumos**: nombre, unidad de medida y stock mínimo.
2. **Cervezas**: catálogo de cervezas a granel.
3. **Compras**: registrar insumo, cantidad y costo (aumenta el stock).
4. **Ventas**: registrar cerveza, litros vendidos y precio (descuenta litros).
5. **Recetas**: cerveza, insumos con sus cantidades y litros que rinde.
6. **Producción**: botón «Preparar» desde la receta que descuenta insumos y suma litros de cerveza a granel en una transacción atómica; si falta algún insumo, indica cuál y cuánto falta sin mover stock.
7. **Stock**: saldo global único de cada insumo y cada cerveza.
8. **Kardex / movimientos**: entradas y salidas generadas por compras, ventas y producción.
9. **Alertas**: aviso activo cuando el saldo de un insumo llega o baja de su mínimo; desaparece al volver a quedar por encima.
10. **Dashboard**: avisos activos, saldos y operaciones recientes.

> **Exclusiones explícitas**: no incluye locales, bodegas, lotes, barriles, envasado ni órdenes de producción (tampoco como menús secundarios ni rutas ocultas).

---

## 2. Requisitos y Versiones de la Base

| Componente | Tecnología / Versión | Notas |
| :--- | :--- | :--- |
| **JDK** | Eclipse Temurin `25.0.5.1` (LTS) | Requerido para compilar y ejecutar el backend |
| **Backend** | Spring Boot `4.2.0` (Maven Wrapper) | WebMVC, Data JPA, Validation, Flyway, Actuator |
| **Base de datos (dev)** | PostgreSQL `17` (`postgres:17-alpine`) | Contenedor Docker via `compose.yaml` |
| **Base de datos (test)** | H2 (modo PostgreSQL) | Ejecución rápida de `mvnw test` sin dependencias externas |
| **Node.js / npm** | `v24.16.0` / `11.13.0` | Requerido para el frontend y OpenSpec CLI |
| **Frontend** | Vue `3.5.46` + TypeScript `6.0.3` + Vite `8.4.0` | Pinia `4.1.0`, Vue Router `5.5.3`, Tailwind CSS `4.3.5`, Vitest `4.1.12` |
| **OpenSpec CLI** | `@fission-ai/openspec` `2.2.0` | Inicializado para `antigravity` en español (`es`) |
| **Docker** | Docker Desktop / Compose `v5.x` | Para levantar PostgreSQL 17 |

---

## 3. Estructura del Proyecto

```text
murken_def/
├── .agents/
│   └── agents/                 # Agentes personalizados (Gemini 4 Neon)
│       ├── spec-architect/agent.md
│       ├── backend-dev/agent.md
│       ├── frontend-dev/agent.md
│       └── qa-reviewer/agent.md
├── openspec/                   # Configuración, specs y cambios de OpenSpec
├── backend/                    # Spring Boot 4.2.0 + Java 25 + Flyway
├── frontend/                   # Vue 3 + TypeScript + Vite + Tailwind CSS v4
├── compose.yaml                # PostgreSQL 17 para desarrollo
├── AGENTS.md                   # Reglas de arquitectura, alcance y exclusiones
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

### 3) Frontend (puerto `5173`)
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

Todos los agentes del proyecto están definidos en `.agents/agents/<nombre>/agent.md` y utilizan siempre **Gemini 4 Neon**, variando únicamente el **nivel de razonamiento** según la complejidad de la tarea:

| Agente | Archivo | Modelo y Razonamiento | Cuándo usarlo |
| :--- | :--- | :--- | :--- |
| **`spec-architect`** | `.agents/agents/spec-architect/agent.md` | **Gemini 4 Neon — High** *(**Extra** en Producción/Kardex)* | Redactar propuestas, specs, contratos REST y esquema SQL/Flyway en `openspec/` antes de codificar cada módulo. |
| **`backend-dev`** | `.agents/agents/backend-dev/agent.md` | **Gemini 4 Neon — Medium** *(CRUDs)* / **High** *(transacciones críticas)* | Implementar migraciones Flyway, entidades, servicios `@Transactional`, endpoints y tests JUnit/MockMvc. |
| **`frontend-dev`** | `.agents/agents/frontend-dev/agent.md` | **Gemini 4 Neon — Medium** *(vistas/stores/tests)* / **Low** *(ajustes visuales)* | Implementar vistas Vue, stores Pinia, formularios y tests Vitest contra los contratos REST. |
| **`qa-reviewer`** | `.agents/agents/qa-reviewer/agent.md` | **Gemini 4 Neon — High** | Auditar código frente a OpenSpec y `AGENTS.md`, correr todas las pruebas y validar ausencia de alcance excluido. |

### Cómo trabajar módulo por módulo
1. **Especificar**: pide al agente principal o a `spec-architect` crear el cambio en OpenSpec (ej. `/openspec-propose "módulo de insumos"` o `openspec new change insumos`).
2. **Revisar**: valida `openspec/changes/<modulo>/` antes de pasar a código.
3. **Implementar**: delega a `backend-dev` y `frontend-dev` ajustando el nivel de razonamiento de **Gemini 4 Neon** en el selector de Antigravity (o en CLI con `/effort low|medium|high|xhigh` o `--model gemini-4-neon-<nivel>`).
4. **Verificar y archivar**: pasa por `qa-reviewer` y, una vez aprobado, archiva el cambio con OpenSpec.
