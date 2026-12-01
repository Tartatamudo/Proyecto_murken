package com.murken.erp.produccion.dto;

import java.math.BigDecimal;

public record ProduccionInsumoResponse(
        Long insumoId,
        String insumoNombre,
        String unidadMedida,
        BigDecimal cantidadConsumida
) {
}
