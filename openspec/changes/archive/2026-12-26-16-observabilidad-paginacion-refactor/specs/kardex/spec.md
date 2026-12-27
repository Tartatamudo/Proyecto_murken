# Spec Delta

## ADDED Requirements

### Requirement: Escritura ligera de Kardex sin consulta posterior descartada
`KardexService.registrarMovimiento()` SHALL retornar la respuesta directamente desde la entidad persistida sin ejecutar un `SELECT` adicional ni *full-table scans* de catálogos tras `saveAndFlush`.

#### Scenario: Registro de movimiento desde módulo transaccional sin SELECT extra
- **WHEN** un servicio transaccional registra una entrada o salida mediante `KardexService`
- **THEN** se inserta exactamente la fila en `kardex_movimientos` y se retorna el DTO sin consultas redundantes de lectura posterior

### Requirement: Enriquecimiento acotado por IDs y parseo centralizado en Kardex
`KardexService.consultar()` y `KardexService.listarRecientes()` SHALL enriquecer nombres y unidades consultando únicamente los `insumoIds`, `cervezaIds` y `barrilStockIds` presentes en la página obtenida, y `KardexController` SHALL reutilizar la utilidad compartida de parseo de fechas.

#### Scenario: Consulta paginada de Kardex sin escaneo completo de catálogos
- **WHEN** el cliente consulta `GET /api/kardex?page=0&size=25`
- **THEN** el sistema enriquece únicamente los identificadores presentes en esos registros manteniendo intactos los nombres, unidades y metadatos de paginación
