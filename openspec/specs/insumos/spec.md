# Spec Canónica — Módulo `insumos`

## 1. Alcance y Propósito
Catálogo de materias primas e insumos cerveceros con su unidad de medida cerrada, stock mínimo configurable y saldo global único. Todo insumo nace con `stock_actual = 0` (los ingresos ocurren únicamente vía Compras).

## 2. Tablas Propias
- `insumos`: `id`, `nombre` (único), `unidad_medida` (`kg`, `g`, `L`, `mL`, `unidad`), `stock_actual` (`NUMERIC(12,3)`, inicial `0`, `>= 0`), `stock_minimo` (`NUMERIC(12,3)`, `>= 0`), `activo`, `created_at`, `updated_at`.

## 3. Contratos REST (`/api/insumos`)

### `GET /api/insumos`
- **Query params**: `activo` (`boolean`, opcional), `q` (`string`, filtro parcial por nombre, opcional).
- **200 OK**:
```json
[
  {
    "id": 1,
    "nombre": "Malta Pale Ale",
    "unidadMedida": "kg",
    "stockActual": 0.000,
    "stockMinimo": 25.000,
    "enAlerta": true,
    "activo": true
  }
]
```

### `GET /api/insumos/{id}`
- **200 OK**: mismo objeto detalle | **404 Not Found** (`ProblemDetail`).

### `POST /api/insumos`
- **Request**:
```json
{
  "nombre": "Malta Pale Ale",
  "unidadMedida": "kg",
  "stockMinimo": 25.000
}
```
- **Validaciones**: `nombre` obligatorio (máx. 120, único), `unidadMedida` en `kg | g | L | mL | unidad`, `stockMinimo >= 0`.
- **201 Created**: devuelve el insumo creado con `stockActual = 0` y `enAlerta = (stockActual <= stockMinimo)`.
- **400 Bad Request**: validación de campos | **409 Conflict**: nombre duplicado.

### `PUT /api/insumos/{id}`
- **Request**: `{ "nombre", "unidadMedida", "stockMinimo" }`.
- **200 OK**: actualiza metadatos (nunca modifica `stockActual` directamente) y reevalúa alerta en la misma transacción.
- **400 / 404 / 409**.

### `PATCH /api/insumos/{id}/estado`
- **Request**: `{ "activo": false }`.
- **200 OK**: actualiza estado activo | **404 Not Found**.

## 4. Servicios Internos
- **Consume**: `AlertaService.evaluarInsumo(insumoId)` al crear o modificar `stockMinimo`.
- **Expone a otros módulos**: `InsumoService`:
  - Lectura de catálogo y saldos (para `recetas`, `stock`, `alertas`).
  - `aumentarStock(insumoId, cantidad)` y `descontarStock(insumoId, cantidad)` con bloqueo pesimista (`FOR UPDATE`) dentro de la transacción llamadora (`compras`, `produccion`).

## 5. Invariantes
- `stock_actual` nunca puede quedar negativo ni editarse manualmente desde CRUD.
- Unidades de medida estrictamente cerradas: `kg`, `g`, `L`, `mL`, `unidad`.

## 6. Frontend (`frontend/src/modules/insumos/`)
- Ruta: `/insumos`.
- Vista CRUD: listado con buscador, filtro de activos, indicador visual de alerta si `stockActual <= stockMinimo`, formulario de creación/edición con selector cerrado de unidad de medida y toggle activar/desactivar.
