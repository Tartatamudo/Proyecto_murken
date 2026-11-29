# Spec Canónica — Módulo `stock`

## 1. Alcance y Propósito
Vista consolidada de solo lectura del **único stock global** del sistema: insumos, cervezas a granel (litros) y barriles llenos (unidades por cerveza y capacidad `20 / 30 / 50 L`).

## 2. Tablas Propias
- Ninguna (lee los saldos reales vía servicios de `insumos`, `cervezas` y `barriles`).

## 3. Contratos REST (`/api/stock`)

### `GET /api/stock`
- **200 OK**:
```json
{
  "insumos": [
    { "id": 1, "nombre": "Malta Pale Ale", "unidadMedida": "kg", "stockActual": 50.000, "stockMinimo": 25.000, "enAlerta": false, "activo": true }
  ],
  "cervezas": [
    { "id": 1, "nombre": "Murken IPA", "estilo": "American IPA", "stockLitros": 90.000, "activo": true }
  ],
  "barriles": [
    { "id": 1, "cervezaId": 1, "cervezaNombre": "Murken IPA", "capacidadLitros": 30, "cantidadLlenos": 4, "litrosEquivalentes": 120.000 }
  ]
}
```

### `GET /api/stock/insumos`
- **Query params**: `soloEnAlerta` (`boolean`), `soloActivos` (`boolean`), `q` (`string`).
- **200 OK**: lista de insumos con sus saldos.

### `GET /api/stock/cervezas`
- **Query params**: `soloActivos` (`boolean`), `q` (`string`).
- **200 OK**: lista de cervezas a granel con sus litros.

### `GET /api/stock/barriles`
- **Query params**: `cervezaId`, `capacidadLitros` (`20 | 30 | 50`).
- **200 OK**: lista de saldos de barriles llenos.

## 4. Servicios Internos
- **Consume** (solo lectura): `InsumoService`, `CervezaService`, `BarrilService`.

## 5. Frontend (`frontend/src/modules/stock/`)
- Ruta: `/stock`.
- Pestañas o secciones claras para **Insumos** (con filtro «Solo en alerta»), **Cervezas a granel (L)** y **Barriles llenos (20/30/50 L)** con buscador unificado.
