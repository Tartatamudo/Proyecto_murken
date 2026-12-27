package com.murken.erp.shared;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FechaFiltroParserTest {

    @Test
    void retornaNullCuandoEsVacioOBlanco() {
        assertThat(FechaFiltroParser.parsear(null, false)).isNull();
        assertThat(FechaFiltroParser.parsear("   ", true)).isNull();
    }

    @Test
    void parseaFechaSimpleInicioYFinDeDiaUtc() {
        OffsetDateTime inicio = FechaFiltroParser.parsear("2026-12-26", false);
        OffsetDateTime fin = FechaFiltroParser.parsear("2026-12-26", true);

        assertThat(inicio).isEqualTo(OffsetDateTime.of(2026, 12, 26, 0, 0, 0, 0, ZoneOffset.UTC));
        assertThat(fin.getYear()).isEqualTo(2026);
        assertThat(fin.getMonthValue()).isEqualTo(12);
        assertThat(fin.getDayOfMonth()).isEqualTo(26);
        assertThat(fin.getHour()).isEqualTo(23);
        assertThat(fin.getMinute()).isEqualTo(59);
        assertThat(fin.getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void parseaIso8601ConOffset() {
        OffsetDateTime parsed = FechaFiltroParser.parsear("2026-12-26T14:30:00-03:00", false);
        assertThat(parsed).isEqualTo(OffsetDateTime.parse("2026-12-26T14:30:00-03:00"));
    }

    @Test
    void rechazaFormatoInvalido() {
        assertThatThrownBy(() -> FechaFiltroParser.parsear("26-12-2026", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato de fecha inválido");
    }
}
