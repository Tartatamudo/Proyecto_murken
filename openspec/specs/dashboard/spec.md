# Spec Canónica — Módulo `dashboard`

## 1. Alcance y Propósito
Pantalla de inicio operativa que consolida en una sola vista: **avisos activos** de stock bajo, **saldos globales** (insumos, cervezas a granel y barriles llenos) y **operaciones recientes** del Kardex.

## 2. Tablas Propias
- Ninguna (módulo agregador de solo lectura).

## 3. Contratos REST (`/api/dashboard`)

### `GET /api/dashboard`
- **Query params**: `limiteOperaciones` (default `10`, máx `50`).
- **200 OK**:
```json
{
  "totalAlertasActivas": 1,
  "alertasActivas": [],
  "saldos": {
    "insumos": [],
    "cervezas": [],
    "barriles": []
  },
  "operacionesRecientes": []
}
```

## 4. Servicios Internos
- **Consume** (solo lectura): `AlertaService`, `StockService`, `KardexService`.

## 5. Frontend (`frontend/src/modules/dashboard/`)
- Ruta: `/` (reemplazará el panel inicial temporal cuando se implementen los módulos funcionales, manteniendo en pie el indicador de salud o enlace de estado).
- Bloques: tarjetas resumen de alertas activas, tabla de saldos globales (insumos críticos, cervezas en litros, barriles llenos) y lista de últimas operaciones del Kardex con accesos directos a los módulos permitidos.
