# Spec Delta — `dashboard`

## ADDED Requirements

### Requirement: Cliente HTTP endurecido, lazy routes y ruta 404
El cliente `src/api/client.ts` SHALL preservar `Accept`/`Content-Type` ante `init.headers`, manejar `204`/cuerpo vacío/JSON inválido sin `SyntaxError`, soportar `AbortController`/timeout y normalizar fallos de red a `ApiError`; `src/router/index.ts` SHALL cargar las 11 vistas con lazy loading y ofrecer ruta catch-all `404`.

#### Scenario: Respuesta 204 o error de red en cliente HTTP
- **WHEN** `apiRequest` recibe HTTP `204 No Content` o un fallo de red (`TypeError`)
- **THEN** devuelve `undefined` en `204` o lanza `ApiError` legible en español sin `SyntaxError`

### Requirement: Sincronización desacoplada con Alertas y accesibilidad global
`dashboard/store.ts` SHALL sincronizar alertas mediante acción explícita en `alertas/store.ts` (sin mutar estado ajeno), `AppTopbar.vue` SHALL reflejar `:aria-expanded` correcto en móvil y escritorio, y `ToastContainer.vue` SHALL ajustarse a pantallas menores a `400px`.

#### Scenario: Toggle de menú en móvil con aria-expanded coherente
- **WHEN** el usuario alterna el menú lateral en viewport móvil
- **THEN** el botón de `AppTopbar.vue` actualiza `aria-expanded` según `mobileMenuOpen`
