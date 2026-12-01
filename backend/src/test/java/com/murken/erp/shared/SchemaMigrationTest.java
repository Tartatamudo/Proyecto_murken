package com.murken.erp.shared;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class SchemaMigrationTest {

    private static final List<String> EXPECTED_DOMAIN_TABLES = List.of(
            "insumos",
            "cervezas",
            "barriles_stock",
            "embarrilados",
            "compras",
            "ventas",
            "recetas",
            "receta_insumos",
            "producciones",
            "produccion_insumos",
            "kardex_movimientos",
            "alertas_stock"
    );

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayAppliesV2AndV3CoreSchemaWithAllExpectedTables() {
        List<String> existingTables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'public'",
                String.class
        );
        Set<String> tableSet = existingTables.stream().collect(Collectors.toSet());

        assertThat(tableSet).containsAll(EXPECTED_DOMAIN_TABLES);

        Integer v2SuccessCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"version\" = '2' AND \"success\" = TRUE",
                Integer.class
        );
        assertThat(v2SuccessCount).isEqualTo(1);

        Integer v3SuccessCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"version\" = '3' AND \"success\" = TRUE",
                Integer.class
        );
        assertThat(v3SuccessCount).isEqualTo(1);
    }

    @Test
    void chkAlertasEstadoRechazaAlertaActivaConActivaInsumoIdNulo() {
        String nombreInsumo = "Insumo Check Test " + System.nanoTime();
        jdbcTemplate.update(
                "INSERT INTO insumos (nombre, unidad_medida, stock_actual, stock_minimo, activo) VALUES (?, 'kg', ?, ?, TRUE)",
                nombreInsumo,
                new BigDecimal("0.000"),
                new BigDecimal("5.000")
        );
        Long insumoId = jdbcTemplate.queryForObject(
                "SELECT id FROM insumos WHERE nombre = ?",
                Long.class,
                nombreInsumo
        );

        try {
            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO alertas_stock (insumo_id, estado, activa_insumo_id, stock_actual_momento, stock_minimo_momento, resuelta_en) VALUES (?, 'ACTIVA', NULL, 0.000, 5.000, NULL)",
                    insumoId
            )).isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            jdbcTemplate.update("DELETE FROM alertas_stock WHERE insumo_id = ?", insumoId);
            jdbcTemplate.update("DELETE FROM insumos WHERE id = ?", insumoId);
        }
    }
}
