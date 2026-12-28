package com.murken.erp.shared;

import org.springframework.jdbc.core.JdbcTemplate;

public final class TestDatabaseCleaner {

    private TestDatabaseCleaner() {
    }

    public static void cleanAll(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.execute("DELETE FROM ventas");
        jdbcTemplate.execute("DELETE FROM embarrilados");
        jdbcTemplate.execute("DELETE FROM produccion_insumos");
        jdbcTemplate.execute("DELETE FROM producciones");
        jdbcTemplate.execute("DELETE FROM receta_insumos");
        jdbcTemplate.execute("DELETE FROM recetas");
        jdbcTemplate.execute("DELETE FROM compras");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
        jdbcTemplate.execute("DELETE FROM insumos");
    }
}
