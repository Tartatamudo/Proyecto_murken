package com.murken.erp.shared;

import java.time.Instant;

public record HealthResponse(
        String status,
        String service,
        String database,
        String version,
        Instant timestamp
) {
}
