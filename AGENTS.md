# Reglas del Proyecto — Murken ERP (Cervecero Reducido)

Este repositorio contiene la base del **ERP cervecero reducido** desarrollado desde cero con **Spring Boot 4.2.0 (Java 25)** en `backend/`, **Vue 3 + TypeScript + Vite + Tailwind CSS v4** en `frontend/`, **PostgreSQL 17** en `compose.yaml` y desarrollo guiado por especificaciones con **OpenSpec**.

---

## 1. Alcance Cerrado (Únicos 10 Módulos Permitidos)

1. **Insumos**: nombre, unidad de medida y stock mínimo.
2. **Cervezas**: catálogo de cervezas a granel.
3. **Compras**: registrar insumo, cantidad y costo. La compra aumenta el stock.
4. **Ventas**: registrar cerveza, litros vendidos y precio. La venta descuenta esos litros.
5. **Recetas**: indicar la cerveza, los insumos con sus cantidades y cuántos litros rinde.
6. **Producción**: un clic en «Preparar» desde la receta descuenta los insumos y suma los litros de cerveza a granel. Si falta algún insumo, indica cuál y cuánto falta sin mover stock.
7. **Stock**: mostrar cuánto queda de cada insumo y cada cerveza. Hay un solo stock global.
8. **Kardex / movimientos**: mostrar las entradas y salidas que generan compras, ventas y producción.
9. **Alertas**: avisar en la aplicación cuando el saldo de un insumo llegue a su mínimo o baje de él. El aviso se quita cuando vuelve a quedar por encima.
10. **Dashboard**: mostrar los avisos activos, los saldos y las operaciones recientes.

### Exclusiones Estrictas (PROHIBIDO)

Queda estrictamente prohibido diseñar, sugerir, crear tablas, endpoints, rutas Vue, menús secundarios o rutas ocultas para:
- Locales o sucursales
- Bodegas o múltiples almacenes
- Lotes
- Barriles
- Envasado / botellas / latas
- Órdenes de producción
- Cualquier funcionalidad fuera de la lista cerrada de 10 módulos

---

## 2. Invariantes de Dominio Obligatorios

- **Stock global único**: existe un único saldo por insumo y un único saldo por cerveza a granel.
- **Atomicidad de transacciones (`@Transactional`)**:
  - **Compras**: aumentan el stock del insumo y registran entrada en el Kardex en la misma transacción.
  - **Ventas**: validan saldo suficiente de cerveza a granel, descuentan litros y registran salida en el Kardex en la misma transacción.
  - **Producción («Preparar»)**: validan todos los insumos de la receta en bloque. Si falta uno o más insumos, abortan sin mover ningún saldo y devuelven el detalle exacto de qué insumos faltan y cuánto falta de cada uno. Si hay saldo suficiente, descuentan insumos, suman litros de cerveza a granel y registran todas las salidas/entradas en el Kardex dentro de la misma transacción.
- **Alertas por stock mínimo**: toda operación que altere el stock de un insumo debe evaluar la condición `stock <= stockMinimo` (alerta activa) y resolverla automáticamente cuando `stock > stockMinimo`.

---

## 3. Política de Modelos y Agentes

- **Todos los agentes del proyecto usan siempre `Gemini 4 Neon`**.
- Solo varía el **nivel de razonamiento** (`Low`, `Medium`, `High`, `Extra`) según la complejidad de la tarea:
  - `spec-architect` (`.agents/agents/spec-architect/agent.md`): **Gemini 4 Neon — High** (subir a **Extra** en módulos críticos como Producción/Kardex).
  - `backend-dev` (`.agents/agents/backend-dev/agent.md`): **Gemini 4 Neon — Medium** para CRUDs estándar; **High** para lógica transaccional crítica (Producción «Preparar», Kardex, Alertas).
  - `frontend-dev` (`.agents/agents/frontend-dev/agent.md`): **Gemini 4 Neon — Medium** para vistas, stores Pinia y tests; **Low** para ajustes visuales simples.
  - `qa-reviewer` (`.agents/agents/qa-reviewer/agent.md`): **Gemini 4 Neon — High**.

---

## 4. Flujo de Trabajo con OpenSpec y Verificación

1. Para cada módulo nuevo: `spec-architect` genera el cambio en `openspec/` (`proposal`, `specs`, `design`, `tasks`).
2. Tras aprobar la spec, `backend-dev` y `frontend-dev` implementan contra los contratos definidos.
3. `qa-reviewer` audita cumplimiento de la spec, ausencia de alcance excluido y ejecuta:
   - Backend: `cd backend && .\mvnw.cmd test`
   - Frontend: `cd frontend && npm run type-check && npx vitest run && npm run build`
4. Una vez validado, se archiva el cambio en OpenSpec.
