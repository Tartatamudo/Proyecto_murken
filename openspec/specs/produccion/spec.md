# Spec Canónica — Módulo `produccion`

## 1. Alcance y Propósito
Ejecuta en un solo clic («Preparar») la fabricación de un lote de receta en cerveza a granel. Valida en bloque todos los insumos requeridos; si falta alguno, aborta sin mover ningún saldo e informa exactamente qué insumos faltan y cuánto falta de cada uno. No crea órdenes de producción ni lotes.

## 2. Tablas Propias
- `producciones`: `id`, `receta_id` FK, `cerveza_id` FK, `litros_producidos` (`> 0`), `fecha`, `observacion`, `created_at`.
- `produccion_insumos`: `id`, `produccion_id` FK, `insumo_id` FK, `cantidad_consumida` (`> 0`) (snapshot inmutable de los insumos descontados).

## 3. Contratos REST (`/api/producciones`)

### `GET /api/producciones`
- **Query params**: `recetaId`, `cervezaId`, `desde`, `hasta`.
- **200 OK**: historial de producciones con `insumosConsumidos[]`.

### `GET /api/producciones/{id}`
- **200 OK** | **404 Not Found**.

### `GET /api/producciones/previsualizar/{recetaId}`
- **200 OK** (solo lectura):
```json
{
  "recetaId": 1,
  "puedePreparar": false,
  "faltantes": [
    {
      "insumoId": 2,
      "nombre": "Lúpulo Citra",
      "unidadMedida": "g",
      "requerido": 500.000,
      "disponible": 320.000,
      "faltante": 180.000
    }
  ]
}
```

### `POST /api/producciones/preparar`
- **Request**: `{ "recetaId": 1, "observacion": "Cocción de la tarde" }`.
- **Ejecución atómica (`@Transactional`)**:
  1. Lee receta activa (`404` si no existe, `409` si está inactiva).
  2. Bloquea en orden ascendente por `insumo_id` (`FOR UPDATE`) todos los insumos de la receta para evitar deadlocks.
  3. Verifica uno por uno `disponible >= requerido`. Si falta **uno o más**: no modifica ningún saldo ni inserta registros y responde **`409 Conflict`** (`ProblemDetail` con propiedad `faltantes[]`: `{ insumoId, nombre, unidadMedida, requerido, disponible, faltante }`).
  4. Si todos alcanzan: descuenta cada insumo, registra `SALIDA` en Kardex por cada insumo (`origen_tipo = PRODUCCION`), suma `litrosRendimiento` a `cervezas.stock_litros`, registra `ENTRADA` en Kardex para la cerveza (`origen_tipo = PRODUCCION`), evalúa alertas de todos los insumos afectados y responde **`201 Created`**.

## 4. Servicios Internos (`@Transactional`)
- **Consume**: `RecetaService`, `InsumoService`, `CervezaService`, `KardexService`, `AlertaService`.

## 5. Frontend (`frontend/src/modules/produccion/`)
- Ruta: `/produccion`.
- Selector/tarjetas de recetas activas con previsualización de disponibilidad y botón principal **«Preparar»**; si retorna `409`, muestra un panel claro con la tabla de insumos faltantes (`requerido`, `disponible`, `faltante`); si retorna `201`, actualiza historial, saldos y alertas.
