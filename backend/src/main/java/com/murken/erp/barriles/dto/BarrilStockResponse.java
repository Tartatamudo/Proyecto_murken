package com.murken.erp.barriles.dto;

import com.murken.erp.barriles.domain.BarrilStock;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

public record BarrilStockResponse(
        Long id,
        Long cervezaId,
        String cervezaNombre,
        int capacidadLitros,
        int cantidadLlenos,
        BigDecimal litrosEquivalentes,
        OffsetDateTime updatedAt
) {
    public static BarrilStockResponse from(BarrilStock stock, String cervezaNombre) {
        int capacidad = stock.getCapacidadLitros().getLitros();
        BigDecimal litrosEquivalentes = BigDecimal.valueOf((long) capacidad * stock.getCantidadLlenos())
                .setScale(3, RoundingMode.HALF_UP);
        return new BarrilStockResponse(
                stock.getId(),
                stock.getCervezaId(),
                cervezaNombre,
                capacidad,
                stock.getCantidadLlenos(),
                litrosEquivalentes,
                stock.getUpdatedAt()
        );
    }
}
