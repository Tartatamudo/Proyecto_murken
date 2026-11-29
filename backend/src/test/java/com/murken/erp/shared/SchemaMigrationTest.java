package com.murken.erp.shared;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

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
    void flywayAppliesV2CoreSchemaWithAllExpectedTables() {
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
    }
}
