-- Migración V4: integridad de índices, checks en alertas,
-- control optimista en recetas y trazabilidad de actor (created_by / anulado_por).
-- Compatible con PostgreSQL 17 y H2 (MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE).
-- Los índices/restricciones UNIQUE (LOWER(nombre)) se aplican en V5 por motor (db/migration-postgres y db/migration-h2).

-- 1. Índices en columnas FK sin índice
CREATE INDEX idx_compras_insumo_id ON compras (insumo_id);
CREATE INDEX idx_ventas_cerveza_id ON ventas (cerveza_id);
CREATE INDEX idx_ventas_barril_stock_id ON ventas (barril_stock_id);
CREATE INDEX idx_embarrilados_cerveza_id ON embarrilados (cerveza_id);
CREATE INDEX idx_recetas_cerveza_id ON recetas (cerveza_id);
CREATE INDEX idx_producciones_receta_id ON producciones (receta_id);
CREATE INDEX idx_producciones_cerveza_id ON producciones (cerveza_id);
CREATE INDEX idx_alertas_stock_insumo_id ON alertas_stock (insumo_id);

-- 3. Unicidad de ingredientes por producción
ALTER TABLE produccion_insumos
    ADD CONSTRAINT uq_produccion_insumos UNIQUE (produccion_id, insumo_id);

-- 4. Checks de no-negatividad en snapshot de alertas
ALTER TABLE alertas_stock
    ADD CONSTRAINT chk_alertas_stock_actual_no_negativo CHECK (stock_actual_momento >= 0);
ALTER TABLE alertas_stock
    ADD CONSTRAINT chk_alertas_stock_minimo_no_negativo CHECK (stock_minimo_momento >= 0);

-- 5. Control de concurrencia optimista (@Version) en recetas
ALTER TABLE recetas
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- 6. Trazabilidad de actor en tablas operativas
ALTER TABLE compras ADD COLUMN created_by VARCHAR(100);
ALTER TABLE compras ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE ventas ADD COLUMN created_by VARCHAR(100);
ALTER TABLE ventas ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE embarrilados ADD COLUMN created_by VARCHAR(100);
ALTER TABLE embarrilados ADD COLUMN anulado_por VARCHAR(100);
ALTER TABLE producciones ADD COLUMN created_by VARCHAR(100);
