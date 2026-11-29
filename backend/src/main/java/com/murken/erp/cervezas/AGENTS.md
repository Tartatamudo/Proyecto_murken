# Módulo Backend: `cervezas`

## Fuente Única de Verdad
- Lee [openspec/specs/cervezas/spec.md](../../../../../../../openspec/specs/cervezas/spec.md) y el `AGENTS.md` raíz antes de editar.

## Modelo y Razonamiento
- **Agente**: `backend-dev` con **Gemini 4 Neon — Medium**.

## Territorio Permitido
- Código: `com.murken.erp.cervezas.{domain,repository,service,dto,web}`
- Tests: `src/test/java/com/murken/erp/cervezas/`

## Reglas de Aislamiento y Dominio
- **Tabla propia**: `cervezas`.
- **Consume**: ninguno.
- **Expone**: `CervezaService` (consultas, `aumentarStockLitros` y `descontarStockLitros` con bloqueo `FOR UPDATE`).
- **Endpoints**: `GET /api/cervezas`, `GET /api/cervezas/{id}`, `POST /api/cervezas`, `PUT /api/cervezas/{id}`, `PATCH /api/cervezas/{id}/estado`.
- **Invariantes**: cerveza a granel en litros, saldo inicial `0`, nunca negativo; prohibido agregar columnas o lógica de botellas o latas.
