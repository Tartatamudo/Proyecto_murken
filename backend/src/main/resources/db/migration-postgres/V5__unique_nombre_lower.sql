-- PostgreSQL 17: índices únicos funcionales insensibles a mayúsculas/minúsculas
CREATE UNIQUE INDEX uq_insumos_nombre_lower ON insumos (LOWER(nombre));
CREATE UNIQUE INDEX uq_cervezas_nombre_lower ON cervezas (LOWER(nombre));
CREATE UNIQUE INDEX uq_recetas_nombre_lower ON recetas (LOWER(nombre));
