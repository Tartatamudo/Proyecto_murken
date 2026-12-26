# Spec Delta — `compras`

## ADDED Requirements

### Requirement: Flujo operativo de dos columnas, preselección y feedback no intrusivo en Compras
La vista `/compras` SHALL presentar en escritorio una disposición balanceada que mantenga visible el formulario de registro junto al historial reciente sin empujar la tabla fuera de pantalla, aceptar el query param opcional `?insumoId=` para preseleccionar un insumo activo desde el Dashboard, y confirmar operaciones mediante notificación tipo toast además de formato monetario `es-CL`.

#### Scenario: Preselección automática desde enlace de alerta en Dashboard
- **WHEN** el usuario navega a `/compras?insumoId=<id>` para un insumo activo existente
- **THEN** el selector del formulario inicializa automáticamente ese insumo para registrar su compra
