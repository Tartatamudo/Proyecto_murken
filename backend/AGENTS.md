# Reglas Backend — Murken ERP (`murken_def/backend`)

Stack: **Spring Boot 4.2.0**, **Java 25 LTS**, **Maven Wrapper (`.\mvnw.cmd`)**, **PostgreSQL 17** (H2 en modo PostgreSQL para tests).

## 1. Configuración JPA / Hibernate

- `spring.jpa.open-in-view: false` obligatorio (no depender de lazy loading en controladores ni serialización).
- `spring.jpa.hibernate.ddl-auto: validate` obligatorio (el esquema lo gestiona exclusivamente Flyway).

## 2. Inyección de Dependencias y Persistencia

- **Constructor injection obligatorio** en todos los beans (`@Service`, `@RestController`, componentes).
- **Prohibido `@Autowired` y `@PersistenceContext` en campos**; si se requiere `EntityManager`, inyectarlo por constructor.
- **Concurrencia pesimista**: operaciones que actualizan saldos globales usan `LockModeType.PESSIMISTIC_WRITE`, adquiriendo locks en **orden ascendente por ID** para prevenir deadlocks, y aplicando `entityManager.refresh()` cuando sea necesario leer estado fresco post-bloqueo.
- **Concurrencia optimista**: mantener `@Version` en la entidad `Receta` para detectar ediciones concurrentes.

## 3. Tipos Numéricos, Errores y Logging

- Usar **`BigDecimal`** para cantidades, litros y montos: `scale=3` (`NUMERIC(12,3)`) para cantidades/litros y `scale=2` (`NUMERIC(12,2)`) para montos monetarios. Prohibido `double` o `float`.
- Toda excepción de dominio/validación se traduce mediante `GlobalExceptionHandler` retornando **`ProblemDetail` (RFC 7807)**.
- Logging exclusivamente vía **SLF4J**; prohibido `System.out.println` y `printStackTrace()`.

## 4. Aislamiento, Base de Datos y Verificación

- Ningún módulo importa repositorios ni hace `JOIN` SQL directo hacia tablas de otro módulo (verificado por **ArchUnit** y `erp_guard.py`).
- Migraciones Flyway `V1__init.sql`, `V2__core_schema.sql` y `V3__hardening_alertas_check.sql` son inmutables; crear siempre `V<n>__*.sql`, añadir índices para toda FK y preservar `UNIQUE (LOWER(nombre))`.
- Verificar cambios antes de cerrar con:
  `.\mvnw.cmd test` (en `backend/` con JDK 25).
