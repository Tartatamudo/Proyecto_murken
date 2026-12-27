package com.murken.erp.shared;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

public final class FechaFiltroParser {

    private FechaFiltroParser() {
    }

    public static OffsetDateTime parsear(String valor, boolean finDeDia) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        try {
            LocalDate fecha = LocalDate.parse(limpio);
            return finDeDia
                    ? fecha.atTime(LocalTime.MAX).atOffset(ZoneOffset.UTC)
                    : fecha.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        } catch (DateTimeParseException ignored) {
            // Intentar formato ISO-8601 completo con zona horaria
        }
        try {
            return OffsetDateTime.parse(limpio);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Formato de fecha inválido: '" + limpio + "'. Use ISO-8601 o YYYY-MM-DD"
            );
        }
    }
}
