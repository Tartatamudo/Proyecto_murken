package com.murken.erp.produccion.dto;

import java.math.BigDecimal;

public record FaltanteInsumoDto(
        Long insumoId,
        String nombre,
        String unidadMedida,
        BigDecimal requerido,
        BigDecimal disponible,
        BigDecimal faltante
) {
}
