package com.murken.erp.produccion.dto;

import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.produccion.domain.Produccion;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record ProduccionResponse(
        Long id,
        Long recetaId,
        String recetaNombre,
        Long cervezaId,
        String cervezaNombre,
        BigDecimal litrosProducidos,
        BigDecimal stockCervezaResultante,
        OffsetDateTime fecha,
        String observacion,
        List<ProduccionInsumoResponse> insumos,
        OffsetDateTime createdAt
) {
    public ProduccionResponse {
        insumos = insumos == null ? List.of() : List.copyOf(insumos);
    }

    public static ProduccionResponse from(
            Produccion produccion,
            String recetaNombre,
            String cervezaNombre,
            BigDecimal stockCervezaResultante,
            Map<Long, InsumoResponse> insumosPorId
    ) {
        List<ProduccionInsumoResponse> insumosResponse = produccion.getInsumos().stream()
                .map(pi -> {
                    InsumoResponse insumo = insumosPorId.get(pi.getInsumoId());
                    String insumoNombre = insumo != null ? insumo.nombre() : null;
                    String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
                    return new ProduccionInsumoResponse(
                            pi.getInsumoId(),
                            insumoNombre,
                            unidadMedida,
                            pi.getCantidadConsumida()
                    );
                })
                .toList();

        return new ProduccionResponse(
                produccion.getId(),
                produccion.getRecetaId(),
                recetaNombre,
                produccion.getCervezaId(),
                cervezaNombre,
                produccion.getLitrosProducidos(),
                stockCervezaResultante,
                produccion.getFecha(),
                produccion.getObservacion(),
                insumosResponse,
                produccion.getCreatedAt()
        );
    }
}
