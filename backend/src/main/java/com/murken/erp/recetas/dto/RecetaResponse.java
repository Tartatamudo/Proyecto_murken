package com.murken.erp.recetas.dto;

import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.recetas.domain.Receta;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record RecetaResponse(
        Long id,
        String nombre,
        Long cervezaId,
        String cervezaNombre,
        BigDecimal litrosRendimiento,
        boolean activa,
        List<RecetaInsumoResponse> insumos,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static RecetaResponse from(
            Receta receta,
            String cervezaNombre,
            Map<Long, InsumoResponse> insumosPorId
    ) {
        List<RecetaInsumoResponse> insumosResponse = receta.getInsumos().stream()
                .map(ri -> {
                    InsumoResponse insumo = insumosPorId.get(ri.getInsumoId());
                    String insumoNombre = insumo != null ? insumo.nombre() : null;
                    String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
                    return new RecetaInsumoResponse(
                            ri.getInsumoId(),
                            insumoNombre,
                            unidadMedida,
                            ri.getCantidad()
                    );
                })
                .toList();

        return new RecetaResponse(
                receta.getId(),
                receta.getNombre(),
                receta.getCervezaId(),
                cervezaNombre,
                receta.getLitrosRendimiento(),
                receta.isActiva(),
                insumosResponse,
                receta.getCreatedAt(),
                receta.getUpdatedAt()
        );
    }
}
