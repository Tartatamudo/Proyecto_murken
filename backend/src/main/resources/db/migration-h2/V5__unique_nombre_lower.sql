-- H2 2.5: columnas generadas + UNIQUE para unicidad insensible a mayúsculas/minúsculas
ALTER TABLE insumos
    ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre));
ALTER TABLE insumos
    ADD CONSTRAINT uq_insumos_nombre_lower UNIQUE (nombre_normalizado);

ALTER TABLE cervezas
    ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre));
ALTER TABLE cervezas
    ADD CONSTRAINT uq_cervezas_nombre_lower UNIQUE (nombre_normalizado);

ALTER TABLE recetas
    ADD COLUMN nombre_normalizado VARCHAR(120) GENERATED ALWAYS AS (LOWER(nombre));
ALTER TABLE recetas
    ADD CONSTRAINT uq_recetas_nombre_lower UNIQUE (nombre_normalizado);
