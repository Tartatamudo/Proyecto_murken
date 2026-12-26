# Reglas del Proyecto — Murken ERP (Cervecero Reducido)

Este repositorio contiene la base del **ERP cervecero reducido** desarrollado desde cero con **Spring Boot 4.2.0 (Java 25)** en `backend/`, **Vue 3 + TypeScript + Vite + Tailwind CSS v4** en `frontend/`, **PostgreSQL 17** en `compose.yaml` y desarrollo guiado por especificaciones con **OpenSpec**.

---

## 1. Alcance Cerrado (Únicos 11 Módulos Permitidos)

1. **Insumos**: nombre, unidad de medida cerrada (`kg`, `g`, `L`, `mL`, `unidad`) y stock mínimo. Todo insumo nace con saldo `0`.
2. **Cervezas**: catálogo de cervezas a granel medidas en litros. Toda cerveza nace con saldo `0`.
3. **Compras**: registrar insumo, cantidad, costo unitario y costo total. La compra aumenta el stock del insumo. Soporta anulación con reversión de stock y movimiento inverso en Kardex.
4. **Ventas**: registrar venta de cerveza **a granel** (litros) o en **barriles llenos** (`20 L`, `30 L`, `50 L`), guardando precio unitario y precio total. Descuenta litros a granel o barriles llenos según corresponda. Soporta anulación con devolución de stock y movimiento inverso en Kardex.
5. **Recetas**: indicar la cerveza, los insumos con sus cantidades y cuántos litros rinde.
6. **Producción**: un clic en «Preparar» desde la receta descuenta los insumos y suma los litros de cerveza a granel. Si falta algún insumo, indica cuál y cuánto falta sin mover stock.
7. **Barriles**: control de stock global de **barriles llenos** únicamente (`20 L`, `30 L`, `50 L`) y operación atómica de **embarrilado** desde cerveza a granel (descuenta litros a granel y suma barriles llenos; soporta anulación).
8. **Stock**: mostrar cuánto queda de cada insumo, cada cerveza a granel y cada presentación de barril lleno. Hay un solo stock global.
9. **Kardex / movimientos**: mostrar las entradas y salidas que generan compras, ventas, producción y embarrilados (incluidas sus anulaciones).
10. **Alertas**: avisar en la aplicación cuando el saldo de un insumo llegue a su mínimo o baje de él. El aviso se quita cuando vuelve a quedar por encima.
11. **Dashboard**: mostrar los avisos activos, los saldos globales y las operaciones recientes.

### Exclusiones Estrictas (PROHIBIDO)

Queda estrictamente prohibido diseñar, sugerir, crear tablas, endpoints, rutas Vue, menús secundarios o rutas ocultas para:
- Locales o sucursales
- Bodegas o múltiples almacenes
- Lotes
- Botellas, latas u otros formatos de envasado
- Barriles vacíos, serializados, préstamos a clientes o devoluciones de envases
- Órdenes de producción
- Cualquier funcionalidad fuera de la lista cerrada de 11 módulos

---

## 2. Arquitectura Modular y Aislamiento

- **Monolito modular por vertical**: cada uno de los 11 módulos posee su propia carpeta en `backend/src/main/java/com/murken/erp/<modulo>/`, su carpeta en `frontend/src/modules/<modulo>/`, su especificación canónica en `openspec/specs/<modulo>/spec.md` y un `AGENTS.md` local dentro de su módulo (22 en total; deben preservarse intactos).
- **Reglas jerárquicas**: antes de editar backend o frontend, respetar también `backend/AGENTS.md` y `frontend/AGENTS.md`.
- **Regla de aislamiento**: ningún módulo accede directamente a repositorios ni tablas de otro módulo; la comunicación entre módulos ocurre únicamente mediante las APIs públicas de sus servicios de aplicación dentro de `@Transactional`. El aislamiento se verifica automáticamente mediante **ArchUnit** en la suite de tests.

## 2.1 Base de Datos y Migraciones Flyway

- **Inmutabilidad de Flyway**: las migraciones ya aplicadas (`V1__init.sql`, `V2__core_schema.sql`, `V3__hardening_alertas_check.sql`) son estrictamente inmutables. Todo cambio de esquema requiere una nueva migración `V<n>__<descripcion>.sql` compatible con **PostgreSQL 17** y **H2 en modo PostgreSQL**.
- **Índices y unicidad**: toda columna de clave foránea (FK) DEBE tener su índice correspondiente. Los nombres de catálogo de entidades maestras deben garantizar unicidad insensible a mayúsculas/minúsculas mediante `UNIQUE (LOWER(nombre))` (o índice único funcional equivalente).

---

## 3. Invariantes de Dominio Obligatorios

- **Stock global único**: existe un único saldo por insumo (`insumos.stock_actual`), un único saldo a granel por cerveza (`cervezas.stock_litros`) y un único saldo por `(cerveza, capacidad_litros)` en barriles llenos (`barriles_stock.cantidad_llenos`). Todo ítem nace en `0`.
- **Atomicidad de transacciones (`@Transactional`)**:
  - **Compras y anulación**: aumentan/revierten el stock del insumo (validando no quedar negativo al anular) y registran el movimiento en Kardex en la misma transacción.
  - **Ventas y anulación**: validan saldo suficiente (litros a granel o barriles llenos según `tipo_venta`), descuentan/devuelven saldo y registran el movimiento en Kardex en la misma transacción.
  - **Producción («Preparar»)**: validan todos los insumos de la receta en bloque. Si falta uno o más insumos, abortan sin mover ningún saldo y devuelven el detalle exacto de qué insumos faltan y cuánto falta de cada uno. Si hay saldo suficiente, descuentan insumos, suman litros de cerveza a granel y registran todas las salidas/entradas en el Kardex dentro de la misma transacción.
  - **Barriles (Embarrilado y anulación)**: validan litros suficientes a granel al embarrilar (o barriles suficientes al anular), actualizan ambos saldos y registran salida + entrada en Kardex en la misma transacción.
- **Alertas por stock mínimo**: toda operación que altere el stock o `stockMinimo` de un insumo evalúa `stock_actual <= stock_minimo` (crea alerta `ACTIVA` si no existe) y la marca `RESUELTA` cuando `stock_actual > stock_minimo`.

---

## 4. Política de Modelos y Agentes

- **Todos los agentes del proyecto usan siempre `Gemini 4 Neon`**.
- Solo varía el **nivel de razonamiento** (`Low`, `Medium`, `High`, `Extra`) según la complejidad de la tarea:
  - `spec-architect` (`.agents/agents/spec-architect/agent.md`): **Gemini 4 Neon — High** (subir a **Extra** en módulos críticos como Producción/Kardex/Barriles).
  - `backend-dev` (`.agents/agents/backend-dev/agent.md`): **Gemini 4 Neon — Medium** para CRUDs estándar; **High** para lógica transaccional crítica (Compras, Ventas, Producción «Preparar», Barriles, Kardex, Alertas).
  - `db-architect` (`.agents/agents/db-architect/agent.md`): **Gemini 4 Neon — High** para migraciones Flyway, índices FK, constraints (`UNIQUE (LOWER(nombre))`, `CHECK`) y compatibilidad PostgreSQL 17 / H2.
  - `frontend-dev` (`.agents/agents/frontend-dev/agent.md`): **Gemini 4 Neon — Medium** para vistas, stores Pinia y tests; **Low** para ajustes visuales simples.
  - `qa-reviewer` (`.agents/agents/qa-reviewer/agent.md`): **Gemini 4 Neon — High**.
- Al trabajar en un módulo específico, el agente debe respetar también el `AGENTS.md` local del módulo y su spec en `openspec/specs/<modulo>/spec.md`.

---

## 5. Flujo de Trabajo con OpenSpec y Verificación

1. Para cada módulo nuevo: `spec-architect` genera/actualiza el cambio en `openspec/` (`proposal`, `specs`, `design`, `tasks`) alineado con `openspec/specs/<modulo>/spec.md`.
2. Tras aprobar el cambio, `backend-dev` y `frontend-dev` implementan dentro de los límites de ese módulo.
3. `qa-reviewer` audita cumplimiento de la spec, aislamiento modular, ausencia de alcance excluido y ejecuta:
   - Backend: `cd backend && .\mvnw.cmd test`
   - Frontend: `cd frontend && npm run type-check && npx vitest run && npm run build`
4. Una vez validado, es **obligatorio** cerrar el cambio en OpenSpec: sincronizar los delta specs hacia `openspec/specs/*/spec.md` (`openspec-sync-specs`), verificar `openspec validate --specs` y archivar el cambio en `openspec/changes/archive/` (`openspec-archive-change`).
