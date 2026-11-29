# Spec Canónica — Módulo `compras`

## 1. Alcance y Propósito
Registro de compras de insumos con cantidad, costo unitario y costo total. Cada compra aumenta el stock global del insumo, registra su entrada en el Kardex y evalúa alertas. Soporta anulación con validación de saldo suficiente.

## 2. Tablas Propias
- `compras`: `id`, `insumo_id` FK, `cantidad` (`> 0`), `costo_unitario` (`>= 0`), `costo_total` (`>= 0`), `estado` (`ACTIVA`, `ANULADA`), `fecha`, `observacion`, `anulada_en`, `motivo_anulacion`, `created_at`.

## 3. Contratos REST (`/api/compras`)

### `GET /api/compras`
- **Query params**: `insumoId`, `estado` (`ACTIVA | ANULADA`), `desde`, `hasta`.
- **200 OK**: lista ordenada por `fecha DESC`:
```json
[
  {
    "id": 10,
    "insumoId": 1,
    "insumoNombre": "Malta Pale Ale",
    "unidadMedida": "kg",
    "cantidad": 50.000,
    "costoUnitario": 1400.00,
    "costoTotal": 70000.00,
    "estado": "ACTIVA",
    "fecha": "2026-11-29T01:00:00Z",
    "observacion": "Saco 25kg x2",
    "anuladaEn": null,
    "motivoAnulacion": null
  }
]
```

### `GET /api/compras/{id}`
- **200 OK** | **404 Not Found**.

### `POST /api/compras`
- **Request**: `{ "insumoId": 1, "cantidad": 50.000, "costoUnitario": 1400.00, "costoTotal": 70000.00, "fecha": "...", "observacion": "..." }` (`fecha` y `observacion` opcionales; si `costoTotal` u otro falta se exige o valida consistencia según payload).
- **201 Created**: devuelve compra registrada + `{ stockResultante, alertaActiva }`.
- **400 Bad Request** (cantidad `<= 0` o costos `< 0`) | **404 Not Found** (insumo inexistente) | **409 Conflict** (insumo inactivo).

### `POST /api/compras/{id}/anular`
- **Request**: `{ "motivo": "Error de digitación en factura" }` (`motivo` obligatorio).
- **200 OK**: marca `estado = ANULADA`, descuenta `cantidad` del insumo, registra `SALIDA` en Kardex (`origen_tipo = ANULACION_COMPRA`) y reevalúa alertas.
- **404 Not Found** | **409 Conflict** (ya estaba anulada o `stock_actual < cantidad` para revertir sin quedar negativo).

## 4. Servicios Internos (`@Transactional`)
- **Consume**: `InsumoService`, `KardexService`, `AlertaService`.

## 5. Frontend (`frontend/src/modules/compras/`)
- Ruta: `/compras`.
- Formulario de registro (selector de insumo activo, cantidad, cálculo automático asistido de `costoUnitario` ↔ `costoTotal` editable), tabla histórica con filtros y acción «Anular» con diálogo de motivo.
