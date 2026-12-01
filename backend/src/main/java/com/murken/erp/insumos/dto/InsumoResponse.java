package com.murken.erp.insumos.dto;

import com.murken.erp.insumos.domain.Insumo;
import com.murken.erp.insumos.domain.UnidadMedida;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InsumoResponse(
        Long id,
        String nombre,
        UnidadMedida unidadMedida,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        boolean activo,
        boolean enAlerta,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static InsumoResponse from(Insumo insumo) {
        return new InsumoResponse(
                insumo.getId(),
                insumo.getNombre(),
                insumo.getUnidadMedida(),
                insumo.getStockActual(),
                insumo.getStockMinimo(),
                insumo.isActivo(),
                insumo.isEnAlerta(),
                insumo.getCreatedAt(),
                insumo.getUpdatedAt()
        );
    }
}
