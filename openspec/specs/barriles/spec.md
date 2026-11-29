# Spec Canónica — Módulo `barriles`

## 1. Alcance y Propósito
Gestiona el **stock global de barriles llenos** por cerveza y capacidad cerrada (`20 L`, `30 L`, `50 L`), junto con la operación atómica de **embarrilado** desde cerveza a granel y su anulación.
- **Exclusiones estrictas**: no gestiona barriles vacíos, códigos/series individuales, préstamos a clientes, devoluciones ni lavado; tampoco botellas o latas.

## 2. Tablas Propias
- `barriles_stock`: `id`, `cerveza_id` FK, `capacidad_litros` (`20 | 30 | 50`), `cantidad_llenos` (`>= 0`), `updated_at`, `UNIQUE (cerveza_id, capacidad_litros)`.
- `embarrilados`: `id`, `cerveza_id` FK, `barril_stock_id` FK, `capacidad_litros` (`20 | 30 | 50`), `cantidad_barriles` (`> 0`), `litros_totales` (`> 0`), `estado` (`ACTIVO | ANULADO`), `fecha`, `observacion`, `anulado_en`, `motivo_anulacion`, `created_at`.

## 3. Contratos REST (`/api/barriles`)

### `GET /api/barriles/stock`
- **Query params**: `cervezaId`, `capacidadLitros` (`20 | 30 | 50`).
- **200 OK**:
```json
[
  {
    "id": 1,
    "cervezaId": 1,
    "cervezaNombre": "Murken IPA",
    "capacidadLitros": 30,
    "cantidadLlenos": 4,
    "litrosEquivalentes": 120.000
  }
]
```

### `GET /api/barriles/embarrilados`
- **Query params**: `cervezaId`, `estado` (`ACTIVO | ANULADO`), `desde`, `hasta`.
- **200 OK**: historial de embarrilados ordenado por `fecha DESC`.

### `POST /api/barriles/embarrilar`
- **Request**: `{ "cervezaId": 1, "capacidadLitros": 30, "cantidadBarriles": 3, "fecha": "...", "observacion": "Embarrilado tarde" }`.
- **Reglas (`@Transactional`)**:
  1. Valida `capacidadLitros` en `{20, 30, 50}` y `cantidadBarriles > 0`.
  2. Calcula `litrosTotales = capacidadLitros * cantidadBarriles`.
  3. Bloquea la cerveza (`FOR UPDATE`) y verifica `stockLitros >= litrosTotales`. Si no alcanza, aborta y devuelve **`409 Conflict`** (`ProblemDetail` con `disponible`, `requerido`, `faltante`).
  4. Descuenta `litrosTotales` de `cervezas.stock_litros` y suma `cantidadBarriles` en `barriles_stock` (creando el registro si aún no existía para `(cerveza_id, capacidad_litros)`).
  5. Registra en Kardex: `SALIDA` de `CERVEZA` (`litrosTotales`) y `ENTRADA` de `BARRIL` (`cantidadBarriles`), ambos con `origen_tipo = EMBARRILADO`.
- **201 Created**: devuelve embarrilado creado y saldos resultantes.

### `POST /api/barriles/embarrilados/{id}/anular`
- **Request**: `{ "motivo": "Error de registro" }`.
- **Reglas (`@Transactional`)**:
  1. Valida que el embarrilado esté `ACTIVO` (`409` si ya fue anulado) y que `barriles_stock.cantidad_llenos >= cantidad_barriles` (`409` si ya fueron vendidos).
  2. Descuenta `cantidad_barriles` de `barriles_stock`, suma `litros_totales` de vuelta a `cervezas.stock_litros` y registra en Kardex `SALIDA` de `BARRIL` + `ENTRADA` de `CERVEZA` con `origen_tipo = ANULACION_EMBARRILADO`.
- **200 OK** | **404 Not Found** | **409 Conflict**.

## 4. Servicios Internos
- **Consume**: `CervezaService`, `KardexService`.
- **Expone a otros módulos**: `BarrilService`:
  - Lectura de stock de barriles llenos (para `stock`).
  - `descontarBarrilesLlenos(cervezaId, capacidadLitros, cantidad)` y `devolverBarrilesLlenos(cervezaId, capacidadLitros, cantidad)` con bloqueo `FOR UPDATE` (para `ventas`).

## 5. Frontend (`frontend/src/modules/barriles/`)
- Ruta: `/barriles`.
- Resumen de barriles llenos por cerveza y capacidad (`20 / 30 / 50 L`), formulario de embarrilado con cálculo previo de litros requeridos vs. disponibles en granel, e historial con botón «Anular».
