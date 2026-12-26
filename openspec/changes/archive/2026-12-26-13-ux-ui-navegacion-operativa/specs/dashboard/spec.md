# Spec Delta — `dashboard`

## ADDED Requirements

### Requirement: Sidebar lateral agrupado para los 11 módulos permitidos
La aplicación SHALL organizar la navegación global de los 11 módulos permitidos en un Sidebar lateral colapsable en escritorio y accesible como panel deslizable en móvil, agrupado en tres bloques funcionales (*Visión general*, *Operación diaria* y *Catálogos*).

#### Scenario: Navegación completa a los 11 módulos desde Sidebar agrupado
- **WHEN** el usuario navega por el Sidebar en escritorio o móvil
- **THEN** visualiza únicamente los 11 módulos agrupados en *Visión general* (`Dashboard`, `Stock`, `Alertas`, `Kardex`), *Operación diaria* (`Compras`, `Producción`, `Barriles`, `Ventas`) y *Catálogos* (`Insumos`, `Cervezas`, `Recetas`)

### Requirement: Barra superior delgada con contexto, salud del sistema y alertas
La aplicación SHALL mantener una barra superior delgada con el botón de menú/colapso, logo de la marca, título de la vista activa, indicador compacto de estado del backend/BD y acceso rápido de alertas con badge numérico.

#### Scenario: Barra superior sin desbordamiento horizontal ni enlaces duplicados
- **WHEN** el usuario abre cualquier ruta del ERP en escritorio o móvil
- **THEN** la barra superior permanece limpia en una sola línea sin repetir los 11 enlaces del Sidebar y mantiene visible el estado de salud del sistema y el contador global de alertas

### Requirement: Jerarquía visual de pirámide invertida en Dashboard
La vista `/` (`DashboardView.vue`) SHALL priorizar los KPIs accionables clicables y una barra compacta de cuatro accesos operativos rápidos (*Compra*, *Preparar receta*, *Embarrilar*, *Venta*), presentar los avisos activos de stock mínimo inmediatamente visibles con nivel visual (`stockActual / stockMinimo`) y enlace directo a comprar el insumo, y evitar duplicar la lista completa de 11 módulos del Sidebar.

#### Scenario: Acceso directo a compra desde un aviso activo en `/`
- **WHEN** existe un insumo en alerta activa en `/` y el usuario hace clic en su acción directa de compra
- **THEN** la aplicación navega a `/compras` preseleccionando el insumo correspondiente para facilitar su reposición inmediata
