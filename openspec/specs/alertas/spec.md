# Spec Canónica — Módulo `alertas`

## 1. Alcance y Propósito
Evalúa y expone avisos dentro de la aplicación cuando el saldo de un insumo llega a su stock mínimo o baja de él (`stock_actual <= stock_minimo`), resolviendo automáticamente el aviso cuando vuelve a quedar por encima (`stock_actual > stock_minimo`).

## 2. Tablas Propias
- `alertas_stock`: `id`, `insumo_id` FK, `estado` (`ACTIVA | RESUELTA`), `activa_insumo_id` (`UNIQUE` cuando está activa, `NULL` cuando está resuelta), `stock_actual_momento`, `stock_minimo_momento`, `creada_en`, `resuelta_en`.

## 3. Contratos REST (`/api/alertas`)

### `GET /api/alertas`
- **Query params**: `estado` (`ACTIVA | RESUELTA | TODAS`, default `ACTIVA`).
- **200 OK**:
```json
[
  {
    "id": 4,
    "insumoId": 1,
    "insumoNombre": "Malta Pale Ale",
    "unidadMedida": "kg",
    "stockActual": 10.000,
    "stockMinimo": 25.000,
    "estado": "ACTIVA",
    "creadaEn": "2026-11-29T01:10:00Z",
    "resueltaEn": null
  }
]
```

### `GET /api/alertas/resumen`
- **200 OK**: `{ "totalActivas": 2 }` (para el badge global del header/barra lateral en Vue).

## 4. Servicios Internos (`@Transactional`)
- **Consume**: `InsumoService` (lectura de `stockActual` y `stockMinimo`).
- **Expone a otros módulos**: `AlertaService`:
  - `evaluarInsumo(insumoId)`:
    - Si `stockActual <= stockMinimo`: si ya existe alerta `ACTIVA`, actualiza `stockActualMomento` y `stockMinimoMomento`; si no existe, crea una nueva alerta `ACTIVA`.
    - Si `stockActual > stockMinimo`: si existe alerta `ACTIVA`, la pasa a `RESUELTA` fijando `activa_insumo_id = NULL` y `resuelta_en = now()`.
  - `listarActivas()` y `contarActivas()` (para `dashboard`).

## 5. Frontend (`frontend/src/modules/alertas/`)
- Ruta: `/alertas`.
- Vista de avisos activos e historial de alertas resueltas, más un store Pinia compartido que mantiene el badge numérico de alertas activas visible en el menú principal y se refresca tras Compras, Producción o edición de Insumos.
