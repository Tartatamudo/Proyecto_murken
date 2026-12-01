package com.murken.erp.alertas.dto;

import com.murken.erp.alertas.domain.EstadoAlerta;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record AlertaResponse(
        Long id,
        Long insumoId,
        String insumoNombre,
        String unidadMedida,
        boolean insumoActivo,
        EstadoAlerta estado,
        BigDecimal stockActualMomento,
        BigDecimal stockMinimoMomento,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        OffsetDateTime creadaEn,
        OffsetDateTime resueltaEn
) {
}
