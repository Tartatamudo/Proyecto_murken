package com.murken.erp.stock.dto;

import com.murken.erp.barriles.dto.BarrilStockResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record StockBarrilItem(
        Long id,
        Long cervezaId,
        String cervezaNombre,
        int capacidadLitros,
        int cantidadLlenos,
        BigDecimal litrosEquivalentes,
        OffsetDateTime updatedAt
) {
    public static StockBarrilItem from(BarrilStockResponse barril) {
        return new StockBarrilItem(
                barril.id(),
                barril.cervezaId(),
                barril.cervezaNombre(),
                barril.capacidadLitros(),
                barril.cantidadLlenos(),
                barril.litrosEquivalentes(),
                barril.updatedAt()
        );
    }
}
