# Módulo Backend: `produccion`

## Fuente Única de Verdad
- Lee [openspec/specs/produccion/spec.md](../../../../../../../openspec/specs/produccion/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — High** (módulo crítico transaccional).

## Territorio Permitido
- Código: `com.murken.erp.produccion.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/produccion/`

## Reglas de Aislamiento y Dominio
- **Tablas propias**: `producciones`, `produccion_insumos`.
- **Consume** (en 1 sola `@Transactional`): `RecetaService`, `InsumoService`, `CervezaService`, `KardexService`, `AlertaService`.
- **Endpoints**: `GET /api/producciones`, `GET /api/producciones/{id}`, `GET /api/producciones/previsualizar/{recetaId}`, `POST /api/producciones/preparar`.
- **Invariantes**: en `POST /api/producciones/preparar`, bloquea insumos en orden ascendente de `id`, valida todos en bloque y si falta uno o más aborta sin mover stock devolviendo `409 Conflict` con `faltantes[]` (`insumoId`, `nombre`, `unidadMedida`, `requerido`, `disponible`, `faltante`). Prohibido crear órdenes de producción o lotes.
