# Spec Canónica — Módulo `ventas`

## 1. Alcance y Propósito
Registro de ventas de cerveza en dos modalidades permitidas: **a granel (litros)** o en **barriles llenos (`20 L`, `30 L`, `50 L`)**, guardando precio unitario y precio total. Valida saldo suficiente, descuenta stock y registra la salida en Kardex. Soporta anulación con devolución de stock.

## 2. Tablas Propias
- `ventas`: `id`, `cerveza_id`, `tipo_venta` (`GRANEL | BARRIL`), `barril_stock_id` (nullable), `capacidad_barril_litros` (`20 | 30 | 50`, nullable), `cantidad_barriles` (nullable), `litros` (`> 0`), `precio_unitario` (`>= 0`), `precio_total` (`>= 0`), `estado` (`ACTIVA | ANULADA`), `fecha`, `observacion`, `anulada_en`, `motivo_anulacion`, `created_at`.

## 3. Contratos REST (`/api/ventas`)

### `GET /api/ventas`
- **Query params**: `cervezaId`, `tipoVenta` (`GRANEL | BARRIL`), `estado` (`ACTIVA | ANULADA`), `desde`, `hasta`.
- **200 OK**: lista ordenada por `fecha DESC`.

### `GET /api/ventas/{id}`
- **200 OK** | **404 Not Found**.

### `POST /api/ventas`
- **Request (modalidad `GRANEL`)**:
```json
{
  "cervezaId": 1,
  "tipoVenta": "GRANEL",
  "litros": 15.000,
  "precioUnitario": 3500.00,
  "precioTotal": 52500.00,
  "observacion": "Venta directa"
}
```
- **Request (modalidad `BARRIL`)**:
```json
{
  "cervezaId": 1,
  "tipoVenta": "BARRIL",
  "capacidadBarrilLitros": 30,
  "cantidadBarriles": 2,
  "precioUnitario": 95000.00,
  "precioTotal": 190000.00,
  "observacion": "Bar centro"
}
```
- **Reglas**:
  - Si `tipoVenta = GRANEL`: descuenta `litros` de `cervezas.stock_litros` y registra `SALIDA` en Kardex (`item_tipo = CERVEZA`, `origen_tipo = VENTA`).
  - Si `tipoVenta = BARRIL`: calcula `litros = capacidadBarrilLitros * cantidadBarriles`, descuenta `cantidadBarriles` de `barriles_stock` y registra `SALIDA` en Kardex (`item_tipo = BARRIL`, `origen_tipo = VENTA`).
- **201 Created**: devuelve venta creada + saldo resultante.
- **400 Bad Request** | **404 Not Found** | **409 Conflict** (`ProblemDetail` con `disponible`, `solicitado`, `faltante` si no alcanza stock a granel o barriles llenos).

### `POST /api/ventas/{id}/anular`
- **Request**: `{ "motivo": "Pedido cancelado" }`.
- **200 OK**: devuelve litros a granel o barriles llenos según `tipoVenta`, registra `ENTRADA` en Kardex (`origen_tipo = ANULACION_VENTA`).
- **404 Not Found** | **409 Conflict** (ya estaba anulada).

## 4. Servicios Internos (`@Transactional`)
- **Consume**: `CervezaService` (si `GRANEL`), `BarrilService` (si `BARRIL`), `KardexService`.

## 5. Frontend (`frontend/src/modules/ventas/`)
- Ruta: `/ventas`.
- Selector de modalidad (`Granel` / `Barriles llenos`), campos dinámicos (litros o capacidad `20/30/50 L` + cantidad), cálculo asistido de precio unitario ↔ total, historial filtrable y botón «Anular».
