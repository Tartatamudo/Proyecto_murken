# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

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
