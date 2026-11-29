# Spec Canónica — Módulo `cervezas`

## 1. Alcance y Propósito
Catálogo de cervezas a granel medidas en litros (`stock_litros`). Toda cerveza nace con `stock_litros = 0` (los ingresos ocurren únicamente vía Producción o anulación de Ventas/Embarrilados). No contempla botellas, latas ni otros envases.

## 2. Tablas Propias
- `cervezas`: `id`, `nombre` (único), `estilo`, `stock_litros` (`NUMERIC(12,3)`, inicial `0`, `>= 0`), `activo`, `created_at`, `updated_at`.

## 3. Contratos REST (`/api/cervezas`)

### `GET /api/cervezas`
- **Query params**: `activo` (`boolean`, opcional), `q` (`string`, opcional).
- **200 OK**:
```json
[
  {
    "id": 1,
    "nombre": "Murken IPA",
    "estilo": "American IPA",
    "stockLitros": 120.000,
    "activo": true
  }
]
```

### `GET /api/cervezas/{id}`
- **200 OK**: detalle | **404 Not Found** (`ProblemDetail`).

### `POST /api/cervezas`
- **Request**: `{ "nombre": "Murken IPA", "estilo": "American IPA" }` (`estilo` opcional, máx. 80).
- **201 Created**: nace con `stockLitros = 0` | **400 Bad Request** | **409 Conflict** (nombre duplicado).

### `PUT /api/cervezas/{id}`
- **Request**: `{ "nombre", "estilo" }`.
- **200 OK**: actualiza nombre/estilo (nunca altera `stockLitros`) | **400 / 404 / 409**.

### `PATCH /api/cervezas/{id}/estado`
- **Request**: `{ "activo": false }`.
- **200 OK** | **404 Not Found**.

## 4. Servicios Internos
- **Consume**: ninguno.
- **Expone a otros módulos**: `CervezaService`:
  - Lectura de catálogo y saldos a granel (`recetas`, `stock`).
  - `aumentarStockLitros(cervezaId, litros)` y `descontarStockLitros(cervezaId, litros)` con bloqueo pesimista (`FOR UPDATE`) para `produccion`, `ventas` y `barriles`.

## 5. Invariantes
- `stock_litros` representa únicamente cerveza a granel en litros y nunca puede ser negativo.

## 6. Frontend (`frontend/src/modules/cervezas/`)
- Ruta: `/cervezas`.
- Vista CRUD con buscador, filtro de activos, creación/edición de nombre y estilo, y saldo actual a granel en litros (solo lectura).
