package com.murken.erp.barriles.dto;

import com.murken.erp.barriles.domain.Embarrilado;
import com.murken.erp.barriles.domain.EstadoEmbarrilado;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record EmbarriladoResponse(
        Long id,
        Long cervezaId,
        String cervezaNombre,
        Long barrilStockId,
        int capacidadLitros,
        int cantidadBarriles,
        BigDecimal litrosTotales,
        EstadoEmbarrilado estado,
        OffsetDateTime fecha,
        String observacion,
        OffsetDateTime anuladoEn,
        String motivoAnulacion,
        BigDecimal stockCervezaResultante,
        Integer cantidadBarrilesResultante,
        OffsetDateTime createdAt
) {
    public static EmbarriladoResponse from(
            Embarrilado embarrilado,
            String cervezaNombre,
            BigDecimal stockCervezaResultante,
            Integer cantidadBarrilesResultante
    ) {
        return new EmbarriladoResponse(
                embarrilado.getId(),
                embarrilado.getCervezaId(),
                cervezaNombre,
                embarrilado.getBarrilStockId(),
                embarrilado.getCapacidadLitros().getLitros(),
                embarrilado.getCantidadBarriles(),
                embarrilado.getLitrosTotales(),
                embarrilado.getEstado(),
                embarrilado.getFecha(),
                embarrilado.getObservacion(),
                embarrilado.getAnuladoEn(),
                embarrilado.getMotivoAnulacion(),
                stockCervezaResultante,
                cantidadBarrilesResultante,
                embarrilado.getCreatedAt()
        );
    }
}
