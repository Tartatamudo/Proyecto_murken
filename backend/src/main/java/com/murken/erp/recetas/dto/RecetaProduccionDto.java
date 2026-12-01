package com.murken.erp.recetas.dto;

import java.math.BigDecimal;
import java.util.List;

public record RecetaProduccionDto(
        Long recetaId,
        String recetaNombre,
        Long cervezaId,
        String cervezaNombre,
        BigDecimal litrosRendimiento,
        boolean activa,
        List<RecetaInsumoProduccionDto> insumos
) {
    public RecetaProduccionDto {
        insumos = insumos == null ? List.of() : List.copyOf(insumos);
    }
}
