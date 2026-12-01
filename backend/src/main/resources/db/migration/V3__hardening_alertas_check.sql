ALTER TABLE alertas_stock
    DROP CONSTRAINT chk_alertas_estado;

ALTER TABLE alertas_stock
    ADD CONSTRAINT chk_alertas_estado CHECK (
        (estado = 'ACTIVA' AND activa_insumo_id IS NOT NULL AND activa_insumo_id = insumo_id AND resuelta_en IS NULL)
        OR (estado = 'RESUELTA' AND activa_insumo_id IS NULL AND resuelta_en IS NOT NULL)
    );
