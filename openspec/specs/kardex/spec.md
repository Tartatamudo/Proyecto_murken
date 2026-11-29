# Spec Canónica — Módulo `kardex`

## 1. Alcance y Propósito
Bitácora inmutable de entradas y salidas de inventario generadas por **Compras**, **Ventas**, **Producción** y **Embarrilados** (incluidas sus anulaciones). Es solo de lectura hacia el usuario final; los registros se insertan únicamente desde servicios internos dentro de la misma `@Transactional` que modifica el saldo.

## 2. Tablas Propias
- `kardex_movimientos`: `id`, `fecha`, `item_tipo` (`INSUMO | CERVEZA | BARRIL`), `insumo_id` / `cerveza_id` / `barril_stock_id` (XOR estricto), `tipo_movimiento` (`ENTRADA | SALIDA`), `origen_tipo` (`COMPRA | ANULACION_COMPRA | VENTA | ANULACION_VENTA | PRODUCCION | EMBARRILADO | ANULACION_EMBARRILADO`), `origen_id`, `cantidad`, `saldo_resultante`, `descripcion`.

## 3. Contratos REST (`/api/kardex`)

### `GET /api/kardex`
- **Query params**: `itemTipo` (`INSUMO | CERVEZA | BARRIL`), `insumoId`, `cervezaId`, `capacidadBarrilLitros`, `tipoMovimiento` (`ENTRADA | SALIDA`), `origenTipo`, `desde`, `hasta`, `page` (default `0`), `size` (default `25`).
- **200 OK** (respuesta paginada):
```json
{
  "content": [
    {
      "id": 12,
      "fecha": "2026-11-29T01:15:00Z",
      "itemTipo": "BARRIL",
      "itemId": 1,
      "itemNombre": "Murken IPA (Barril 30 L)",
      "unidadMedida": "barril",
      "tipoMovimiento": "ENTRADA",
      "origenTipo": "EMBARRILADO",
      "origenId": 3,
      "cantidad": 3.000,
      "saldoResultante": 4.000,
      "descripcion": "Embarrilado #3: 3 x 30 L"
    }
  ],
  "page": 0,
  "size": 25,
  "totalElements": 1,
  "totalPages": 1
}
```

## 4. Servicios Internos
- **Consume**: lecturas mínimas de nombres de ítem o joins controlados para proyección de listado.
- **Expone a otros módulos**: `KardexService`:
  - `registrarEntradaInsumo(insumoId, origenTipo, origenId, cantidad, saldoResultante, descripcion)`
  - `registrarSalidaInsumo(insumoId, origenTipo, origenId, cantidad, saldoResultante, descripcion)`
  - `registrarEntradaCerveza(cervezaId, origenTipo, origenId, cantidad, saldoResultante, descripcion)`
  - `registrarSalidaCerveza(cervezaId, origenTipo, origenId, cantidad, saldoResultante, descripcion)`
  - `registrarEntradaBarril(barrilStockId, origenTipo, origenId, cantidadBarriles, saldoResultante, descripcion)`
  - `registrarSalidaBarril(barrilStockId, origenTipo, origenId, cantidadBarriles, saldoResultante, descripcion)`
  - `listarRecientes(int limite)` (para `dashboard`).

## 5. Frontend (`frontend/src/modules/kardex/`)
- Ruta: `/kardex`.
- Tabla paginada con filtros por tipo de ítem (`Insumo`, `Cerveza granel`, `Barril`), entrada/salida, origen y rango de fechas.
