# Spec Canónica — Módulo `recetas`

## 1. Alcance y Propósito
Define las recetas de producción: cerveza objetivo, litros a granel que rinde una preparación y lista de insumos con sus cantidades requeridas.

## 2. Tablas Propias
- `recetas`: `id`, `nombre` (único), `cerveza_id` FK, `litros_rendimiento` (`> 0`), `activa`, `created_at`, `updated_at`.
- `receta_insumos`: `id`, `receta_id` FK (`ON DELETE CASCADE`), `insumo_id` FK, `cantidad` (`> 0`), `UNIQUE (receta_id, insumo_id)`.

## 3. Contratos REST (`/api/recetas`)

### `GET /api/recetas`
- **Query params**: `cervezaId`, `activa`.
- **200 OK**:
```json
[
  {
    "id": 1,
    "nombre": "Receta IPA 100L",
    "cervezaId": 1,
    "cervezaNombre": "Murken IPA",
    "litrosRendimiento": 100.000,
    "activa": true,
    "insumos": [
      { "insumoId": 1, "insumoNombre": "Malta Pale Ale", "unidadMedida": "kg", "cantidad": 22.000 }
    ]
  }
]
```

### `GET /api/recetas/{id}`
- **200 OK** | **404 Not Found**.

### `POST /api/recetas`
- **Request**: `{ "nombre", "cervezaId", "litrosRendimiento", "insumos": [{ "insumoId", "cantidad" }] }`.
- **Validaciones**: `insumos` no vacío, sin `insumoId` duplicados, cantidades `> 0`, cerveza e insumos existentes.
- **201 Created** | **400 Bad Request** | **404 Not Found** | **409 Conflict** (nombre duplicado).

### `PUT /api/recetas/{id}`
- **Request**: mismo payload; reemplaza líneas de `receta_insumos` dentro de `@Transactional`.
- **200 OK** | **400 / 404 / 409**.

### `PATCH /api/recetas/{id}/estado`
- **Request**: `{ "activa": false }`.
- **200 OK** | **404 Not Found**.

## 4. Servicios Internos
- **Consume**: `CervezaService`, `InsumoService` (validación de existencia).
- **Expone a otros módulos**: `RecetaService.obtenerRecetaParaProduccion(recetaId)` (solo lectura para `produccion`).

## 5. Frontend (`frontend/src/modules/recetas/`)
- Ruta: `/recetas`.
- Listado con detalle de rendimiento e ingredientes, formulario dinámico para agregar/quitar líneas de insumos (evitando duplicados), edición y acceso directo al botón «Preparar» del módulo `produccion`.
