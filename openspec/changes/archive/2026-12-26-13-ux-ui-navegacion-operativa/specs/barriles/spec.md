# Spec Delta — `barriles`

## ADDED Requirements

### Requirement: Disposición paralela, estado vacío guiado y formato uniforme en Barriles
La vista `/barriles` SHALL presentar en escritorio el formulario de embarrilado junto al stock de barriles llenos (`20 / 30 / 50 L`) e historial, incluir en su estado vacío de stock un acceso directo al módulo de Producción para generar cerveza a granel y emitir confirmación por toast tras embarrilar o anular.

#### Scenario: Estado vacío accionable sin barriles llenos registrados
- **WHEN** no existen registros en `barriles_stock` al abrir `/barriles`
- **THEN** el estado vacío informa que aún no hay barriles llenos e incluye un enlace directo hacia `/produccion`
