# Spec Delta — `dashboard`

## ADDED Requirements

### Requirement: Seguridad HTTP base, CORS saneado y manejo global de 409 Conflict
La API SHALL proteger `/api/**` mediante autenticación HTTP Basic stateless manteniendo `/api/health`, `/actuator/health` y `OPTIONS` públicos, aplicar `.trim()` en orígenes CORS sin exponer `DELETE`, y traducir `DataIntegrityViolationException` a HTTP `409 Conflict`.

#### Scenario: Acceso sin credenciales a endpoint protegido vs salud pública
- **WHEN** un cliente sin credenciales invoca `GET /api/dashboard` y `GET /api/health`
- **THEN** `/api/dashboard` responde HTTP `401 Unauthorized` y `/api/health` responde HTTP `200 OK`
