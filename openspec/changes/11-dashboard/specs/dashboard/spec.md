# Spec Delta — `dashboard`

## ADDED Requirements

### Requirement: Límite acotado de operaciones recientes en Dashboard
El endpoint `GET /api/dashboard` SHALL aceptar `limiteOperaciones` (por defecto `10`, validado entre `1` y `50`) devolviendo las últimas entradas/salidas del Kardex ordenadas cronológicamente en orden descendente.

#### Scenario: Respeto del límite de operaciones recientes
- **WHEN** se consulta `GET /api/dashboard?limiteOperaciones=5` y existen más de 5 movimientos en Kardex
- **THEN** el campo `operacionesRecientes` contiene exactamente los 5 movimientos más recientes

### Requirement: Actualización sincronizada del estado de alertas y saldos en `/`
La vista `DashboardView.vue` SHALL cargar `GET /api/dashboard` al montarse, sincronizar `useAlertasStore` y permitir recargar manualmente los datos sin perder la navegación de los 11 módulos.

#### Scenario: Recarga manual de datos en Dashboard
- **WHEN** el usuario hace clic en «Actualizar» en `/`
- **THEN** el Dashboard vuelve a consultar `GET /api/dashboard` y muestra los valores actualizados
