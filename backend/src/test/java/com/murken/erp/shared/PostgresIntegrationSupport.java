package com.murken.erp.shared;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class PostgresIntegrationSupport {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void configurePostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> resolveSetting(
                "PG_TEST_URL", "jdbc:postgresql://localhost:5432/murken_erp_test"));
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.datasource.username", () -> resolveSetting("PG_TEST_USER", "murken"));
        registry.add("spring.datasource.password", () -> resolveSetting("PG_TEST_PASSWORD", "murken_dev"));
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "16");
    }

    private static String resolveSetting(String key, String defaultValue) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp;
        }
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env;
        }
        return defaultValue;
    }

    @BeforeEach
    void verifyIsolatedPostgresAndTruncate() {
        String currentDatabase = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
        assertThat(currentDatabase)
                .as("Las pruebas de integración nunca deben ejecutarse sobre la base de desarrollo 'murken_erp'")
                .isNotBlank()
                .isNotEqualToIgnoringCase("murken_erp");

        Integer v3Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '3' AND success = TRUE",
                Integer.class
        );
        assertThat(v3Success).isEqualTo(1);

        jdbcTemplate.execute("""
                TRUNCATE TABLE ventas, embarrilados, produccion_insumos, producciones,
                receta_insumos, recetas, compras, kardex_movimientos,
                alertas_stock, barriles_stock, cervezas, insumos
                RESTART IDENTITY CASCADE
                """);
    }
}
