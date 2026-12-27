# Spec Canónica — `dashboard`

## Purpose

Consolida en la pantalla principal del ERP los avisos activos de stock mínimo, los saldos globales (insumos, cervezas a granel y barriles llenos) y las operaciones recientes registradas en Kardex.

## Requirements

### Requirement: Consolidación de avisos, saldos y operaciones recientes
El módulo `dashboard` SHALL exponer `GET /api/dashboard?limiteOperaciones=` agregando en modo solo lectura los datos provenientes de `AlertaService`, `StockService` y `KardexService`.

#### Scenario: Consulta del resumen operativo principal
- **WHEN** el cliente solicita `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema responde HTTP `200 OK` con `totalAlertasActivas`, `alertasActivas[]`, `saldos` (`insumos`, `cervezas`, `barriles`) y `operacionesRecientes[]`

### Requirement: Presentación operativa en ruta raíz
La aplicación SHALL mostrar en la ruta `/` (`DashboardView`) los avisos activos destacados, el resumen de saldos globales y las últimas operaciones del Kardex con enlaces directos a los 11 módulos permitidos.

#### Scenario: Visibilidad inmediata de alerta activa en el Dashboard
- **WHEN** existe al menos una alerta activa al cargar `/`
- **THEN** el Dashboard destaca el listado de insumos bajo mínimo junto a los saldos globales y movimientos recientes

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

### Requirement: Instantánea única en lectura consolidada del Dashboard
`DashboardService` SHALL ejecutar la consolidación de alertas activas, saldos globales y operaciones recientes bajo aislamiento transaccional `REPEATABLE_READ` de solo lectura para mantener coherencia entre contadores, saldos y movimientos del Kardex frente a escrituras concurrentes.

#### Scenario: Coherencia entre saldos y operaciones recientes bajo concurrencia
- **WHEN** se consulta `GET /api/dashboard` de forma concurrente con una compra, producción, embarrilado o venta que confirma durante la lectura
- **THEN** `alertasActivas`, `saldos` y `operacionesRecientes` reflejan exactamente la misma instantánea confirmada de base de datos

### Requirement: Sidebar lateral agrupado para los 11 módulos permitidos
La aplicación SHALL organizar la navegación global de los 11 módulos permitidos en un Sidebar lateral colapsable en escritorio y accesible como panel deslizable en móvil, agrupado en tres bloques funcionales (*Resumen*, *Día a día* y *Productos y recetas*).

#### Scenario: Navegación completa a los 11 módulos desde Sidebar agrupado
- **WHEN** el usuario navega por el Sidebar en escritorio o móvil
- **THEN** visualiza únicamente los 11 módulos agrupados en *Resumen* (Inicio, Inventario, Alertas, Movimientos), *Día a día* (Compras, Producción, Barriles, Ventas) y *Productos y recetas* (Insumos, Cervezas, Recetas)

### Requirement: Barra superior delgada con contexto y alertas
La aplicación SHALL mantener una barra superior delgada con el botón de menú/colapso, logo de la marca (Murken), título de la vista activa y acceso rápido de alertas con badge numérico.

#### Scenario: Barra superior sin desbordamiento horizontal ni enlaces duplicados
- **WHEN** el usuario abre cualquier ruta del ERP en escritorio o móvil
- **THEN** la barra superior permanece limpia en una sola línea sin repetir los 11 enlaces del Sidebar y mantiene visible el contador global de alertas

### Requirement: Jerarquía visual de pirámide invertida en Dashboard
La vista / (DashboardView.vue) SHALL priorizar los KPIs accionables clicables y una barra compacta de cuatro accesos operativos rápidos (*Registrar compra*, *Preparar cerveza*, *Embarrilar*, *Registrar venta*), presentar los avisos activos de stock mínimo inmediatamente visibles con nivel visual (stockActual / stockMinimo) y enlace directo a comprar el insumo, y evitar duplicar la lista completa de 11 módulos del Sidebar.

#### Scenario: Acceso directo a compra desde un aviso activo en /
- **WHEN** existe un insumo en alerta activa en / y el usuario hace clic en su acción directa de compra
- **THEN** la aplicación navega a /compras preseleccionando el insumo correspondiente para facilitar su reposición inmediata

### Requirement: Cliente HTTP endurecido, lazy routes y ruta 404
El cliente `src/api/client.ts` SHALL preservar `Accept`/`Content-Type` ante `init.headers`, adjuntar automáticamente `Authorization: Basic <token>` cuando exista sesión activa respetando cualquier header `Authorization` explícito del llamador, notificar al handler `onUnauthorized` ante HTTP `401` lanzando `ApiError` en español (`"Sesión no autorizada o credenciales inválidas."`), manejar `204`/cuerpo vacío/JSON inválido sin `SyntaxError`, soportar `AbortController`/timeout y normalizar fallos de red a `ApiError`; `src/router/index.ts` SHALL cargar las 11 vistas con lazy loading y ofrecer ruta catch-all `404`.

#### Scenario: Respuesta 204 o error de red en cliente HTTP
- **WHEN** `apiRequest` recibe HTTP `204 No Content` o un fallo de red (`TypeError`)
- **THEN** devuelve `undefined` en `204` o lanza `ApiError` legible en español sin `SyntaxError`

#### Scenario: Inyección automática y override explícito de Authorization Basic
- **WHEN** existe un token Basic activo y el llamador ejecuta `apiRequest` sin `Authorization` o con un `Authorization` explícito en `init.headers`
- **THEN** envía `Authorization: Basic <token>` en el primer caso y respeta sin sobrescribir el encabezado explícito del llamador en el segundo caso

#### Scenario: Respuesta 401 Unauthorized dispara limpieza de sesión
- **WHEN** el backend responde HTTP `401 Unauthorized` en una solicitud sin supresión explícita del handler
- **THEN** `apiRequest` invoca el callback `onUnauthorized` y lanza `ApiError` con estado `401` y mensaje `"Sesión no autorizada o credenciales inválidas."`

### Requirement: Sincronización desacoplada con Alertas y accesibilidad global
`dashboard/store.ts` SHALL sincronizar alertas mediante acción explícita en `alertas/store.ts` (sin mutar estado ajeno), `AppTopbar.vue` SHALL reflejar `:aria-expanded` correcto en móvil y escritorio, y `ToastContainer.vue` SHALL ajustarse a pantallas menores a `400px`.

#### Scenario: Toggle de menú en móvil con aria-expanded coherente
- **WHEN** el usuario alterna el menú lateral en viewport móvil
- **THEN** el botón de `AppTopbar.vue` actualiza `aria-expanded` según `mobileMenuOpen`

### Requirement: Seguridad HTTP base, CORS saneado y manejo global de 409 Conflict
La API SHALL proteger `/api/**` mediante autenticación HTTP Basic stateless manteniendo `/api/health`, `/actuator/health` y `OPTIONS` públicos, aplicar `.trim()` en orígenes CORS sin exponer `DELETE`, y traducir `DataIntegrityViolationException` a HTTP `409 Conflict`.

#### Scenario: Acceso sin credenciales a endpoint protegido vs salud pública
- **WHEN** un cliente sin credenciales invoca `GET /api/dashboard` y `GET /api/health`
- **THEN** `/api/dashboard` responde HTTP `401 Unauthorized` y `/api/health` responde HTTP `200 OK`

### Requirement: Consolidación del Dashboard sin lecturas redundantes de catálogos
`DashboardService.obtenerResumen()` SHALL evitar *full-table scans* redundantes al componer `alertasActivas`, `saldos` y `operacionesRecientes`, manteniendo el aislamiento transaccional `REPEATABLE_READ` de solo lectura y la misma estructura de respuesta.

#### Scenario: Resumen consistente del Dashboard reutilizando saldos ya cargados
- **WHEN** el cliente consulta `GET /api/dashboard?limiteOperaciones=10`
- **THEN** el sistema devuelve `totalAlertasActivas`, `alertasActivas`, `saldos` y `operacionesRecientes` bajo una instantánea consistente sin consultar repetidamente las tablas completas de insumos, cervezas y barriles

### Requirement: Versión dinámica en health check y manejo global RFC 7807
`GET /api/health` SHALL reportar la versión de compilación desde `BuildProperties` (con fallback configurable `${app.version}`) sin hardcodear la versión en código, y `GlobalExceptionHandler` SHALL responder en formato `ProblemDetail` RFC 7807 para errores transversales incluyendo fallback `500 Internal Server Error` sin exponer stacktraces ni secretos.

#### Scenario: Respuesta de salud con versión configurada o de compilación
- **WHEN** el cliente consulta `GET /api/health`
- **THEN** la respuesta incluye el campo `version` proveniente de `BuildProperties` o de la propiedad `app.version`

#### Scenario: Error inesperado traducido a ProblemDetail 500
- **WHEN** ocurre una excepción no controlada en un controlador REST
- **THEN** `GlobalExceptionHandler` registra el error en `SLF4J` y responde HTTP `500 Internal Server Error` en formato `ProblemDetail` sin filtrar detalles internos ni credenciales

### Requirement: Gestión de sesión HTTP Basic en frontend con codificación UTF-8
El store de autenticación SHALL mantener estado reactivo (`username`, `isAuthenticated`, `authError`) y guardar el token Basic únicamente en `sessionStorage` (sin `localStorage`, sin credenciales hardcodeadas ni logs de contraseñas), codificando `usuario:contraseña` en Base64 UTF-8 seguro, validando credenciales contra `GET /api/alertas/resumen` y exponiendo acciones de inicio, cierre y manejo de sesión no autorizada.

#### Scenario: Inicio de sesión exitoso con caracteres UTF-8
- **WHEN** el usuario envía credenciales válidas que contienen caracteres no ASCII (por ejemplo `ñ` o tildes)
- **THEN** el sistema codifica `usuario:contraseña` en Base64 UTF-8 sin error, valida contra `GET /api/alertas/resumen`, almacena el token y el usuario en `sessionStorage` y establece `isAuthenticated` en `true`

#### Scenario: Credenciales rechazadas con 401
- **WHEN** `GET /api/alertas/resumen` responde HTTP `401 Unauthorized` durante el inicio de sesión
- **THEN** el sistema no persiste credenciales en `sessionStorage`, mantiene `isAuthenticated` en `false` y registra un mensaje claro de error en `authError`

#### Scenario: Cierre de sesión y limpieza de credenciales
- **WHEN** el usuario cierra sesión o ocurre un `401 Unauthorized` en una solicitud autenticada
- **THEN** el sistema elimina el token y el usuario de `sessionStorage`, establece `isAuthenticated` en `false` y limpia el estado de sesión

### Requirement: Gate de acceso de sesión a nivel shell y cierre de sesión en barra superior
La aplicación SHALL renderizar una pantalla de acceso accesible a nivel shell (`App.vue`) cuando no exista sesión activa, sin añadir rutas al router de los 11 módulos ni invocar `alertasStore.refrescarResumen()` antes de autenticarse; al iniciar sesión SHALL disparar `alertasStore.refrescarResumen()` y mostrar el usuario activo con un botón discreto «Cerrar sesión» en `AppTopbar.vue`.

#### Scenario: Bloqueo del shell y llamadas previas al inicio de sesión
- **WHEN** la aplicación se carga sin sesión activa en `sessionStorage`
- **THEN** muestra el formulario de acceso accesible con etiquetas asociadas, `autocomplete`, foco inicial en usuario y guard contra doble envío, sin montar vistas protegidas ni disparar `alertasStore.refrescarResumen()`

#### Scenario: Carga automática del resumen de alertas al autenticarse
- **WHEN** el inicio de sesión finaliza con éxito
- **THEN** se oculta el formulario de acceso, se monta el shell de los 11 módulos y se ejecuta automáticamente `alertasStore.refrescarResumen()`

#### Scenario: Cierre de sesión desde la barra superior
- **WHEN** el usuario autenticado hace clic en «Cerrar sesión» en la barra superior
- **THEN** se limpian las credenciales temporales y vuelve a mostrarse el formulario de acceso a nivel shell
