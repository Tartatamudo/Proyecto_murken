package com.murken.erp.shared;

import java.time.Instant;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final String serviceName;
    private final String appVersion;

    public HealthController(
            JdbcTemplate jdbcTemplate,
            @Value("${spring.application.name:murken-erp-backend}") String serviceName,
            @Value("${app.version:0.0.1-SNAPSHOT}") String fallbackVersion,
            ObjectProvider<BuildProperties> buildPropertiesProvider
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.serviceName = serviceName;
        BuildProperties buildProperties = buildPropertiesProvider.getIfAvailable();
        this.appVersion = (buildProperties != null && buildProperties.getVersion() != null)
                ? buildProperties.getVersion()
                : fallbackVersion;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> health() {
        try {
            String schemaStatus = jdbcTemplate.queryForObject(
                    "SELECT meta_value FROM app_metadata WHERE meta_key = 'schema_status'",
                    String.class
            );
            boolean dbUp = "initialized".equals(schemaStatus);
            HealthResponse body = new HealthResponse(
                    dbUp ? "UP" : "DOWN",
                    serviceName,
                    dbUp ? "UP" : "DOWN",
                    appVersion,
                    Instant.now()
            );
            return dbUp
                    ? ResponseEntity.ok(body)
                    : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        } catch (Exception ex) {
            HealthResponse body = new HealthResponse(
                    "DOWN",
                    serviceName,
                    "DOWN",
                    appVersion,
                    Instant.now()
            );
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }
}
