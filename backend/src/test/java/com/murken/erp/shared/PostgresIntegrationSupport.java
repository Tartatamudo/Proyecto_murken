package com.murken.erp.shared;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class PostgresIntegrationSupport {

    private static final String DEFAULT_IMAGE = "postgres:17-alpine";
    private static PostgreSQLContainer postgresContainer;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void configurePostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.flyway.locations", () -> "classpath:db/migration,classpath:db/migration-postgres");

        String externalUrl = resolveSetting("PG_TEST_URL", null);
        if (externalUrl != null && !externalUrl.isBlank()) {
            registry.add("spring.datasource.url", () -> externalUrl);
            registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
            registry.add("spring.datasource.username", () -> resolveSetting("PG_TEST_USER", "murken"));
            registry.add("spring.datasource.password", () -> resolveSetting("PG_TEST_PASSWORD", "murken_dev"));
            registry.add("spring.datasource.hikari.maximum-pool-size", () -> "16");
            return;
        }

        PostgreSQLContainer container = getOrStartContainer();
        registry.add("spring.datasource.url", container::getJdbcUrl);
        registry.add("spring.datasource.driver-class-name", container::getDriverClassName);
        registry.add("spring.datasource.username", container::getUsername);
        registry.add("spring.datasource.password", container::getPassword);
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "16");
    }

    private static synchronized PostgreSQLContainer getOrStartContainer() {
        if (postgresContainer == null) {
            postgresContainer = new PostgreSQLContainer(DEFAULT_IMAGE)
                    .withDatabaseName("murken_erp_test")
                    .withUsername("murken")
                    .withPassword("murken_dev");
            postgresContainer.start();
        }
        return postgresContainer;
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
        Integer v5Success = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '5' AND success = TRUE",
                Integer.class
        );
        assertThat(v3Success).isEqualTo(1);
        assertThat(v5Success).isEqualTo(1);

        jdbcTemplate.execute("""
                TRUNCATE TABLE ventas, embarrilados, produccion_insumos, producciones,
                receta_insumos, recetas, compras, kardex_movimientos,
                alertas_stock, barriles_stock, cervezas, insumos
                RESTART IDENTITY CASCADE
                """);
    }
}
