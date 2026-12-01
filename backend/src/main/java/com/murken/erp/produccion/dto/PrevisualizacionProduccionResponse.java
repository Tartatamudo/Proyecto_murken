package com.murken.erp.produccion.dto;

import java.math.BigDecimal;
import java.util.List;

public record PrevisualizacionProduccionResponse(
        Long recetaId,
        String recetaNombre,
        boolean recetaActiva,
        Long cervezaId,
        String cervezaNombre,
        BigDecimal litrosRendimiento,
        boolean puedePreparar,
        List<PrevisualizacionInsumoDto> insumos,
        List<FaltanteInsumoDto> faltantes
) {
    public PrevisualizacionProduccionResponse {
        insumos = insumos == null ? List.of() : List.copyOf(insumos);
        faltantes = faltantes == null ? List.of() : List.copyOf(faltantes);
    }
}
