package com.murken.erp.recetas.dto;

import java.math.BigDecimal;

public record RecetaInsumoProduccionDto(
        Long insumoId,
        String insumoNombre,
        String unidadMedida,
        BigDecimal cantidad
) {
}
