# Módulo Backend: `insumos`

## Fuente Única de Verdad
- Lee [openspec/specs/insumos/spec.md](../../../../../../../openspec/specs/insumos/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — Medium**.

## Territorio Permitido
- Código: `com.murken.erp.insumos.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/insumos/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `insumos` (nunca consultes ni modifiques otras tablas directamente).
- **Consume**: `AlertaService.evaluarInsumo(insumoId)` al crear o editar `stockMinimo`.
- **Expone**: `InsumoService` (consultas, `aumentarStock` y `descontarStock` con bloqueo `FOR UPDATE`).
- **Endpoints**: `GET /api/insumos`, `GET /api/insumos/{id}`, `POST /api/insumos`, `PUT /api/insumos/{id}`, `PATCH /api/insumos/{id}/estado`.
- **Invariantes**: todo insumo nace con `stock_actual = 0`; unidades cerradas (`kg`, `g`, `L`, `mL`, `unidad`); nunca permitir saldo negativo ni edición manual de `stock_actual`.
