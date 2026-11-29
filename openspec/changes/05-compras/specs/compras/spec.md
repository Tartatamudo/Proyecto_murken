# Spec Delta — `compras`

## ADDED Requirements

### Requirement: Consulta filtrable e historial de compras
El sistema SHALL permitir consultar compras mediante `GET /api/compras` (filtros `insumoId`, `estado`, `desde`, `hasta`) y `GET /api/compras/{id}` ordenadas por `fecha DESC`, exponiendo `costoUnitario`, `costoTotal`, `estado` y datos de anulación.

#### Scenario: Rechazo de compra sobre insumo inactivo o inexistente
- **WHEN** se envía `POST /api/compras` con un `insumoId` inexistente o inactivo
- **THEN** el sistema responde HTTP `404 Not Found` o `409 Conflict` sin alterar inventarios

### Requirement: Interfaz de registro y anulación de compras
La vista `/compras` SHALL ofrecer un formulario con selector de insumos activos, cálculo asistido entre `costoUnitario` y `costoTotal`, historial filtrable y diálogo de anulación con motivo, refrescando el badge global de alertas tras cada operación.

#### Scenario: Anulación exitosa desde la interfaz de compras
- **WHEN** el usuario confirma la anulación de una compra activa ingresando el `motivo`
- **THEN** la aplicación llama a `POST /api/compras/{id}/anular`, actualiza el listado a `ANULADA` y refresca `useAlertasStore`
