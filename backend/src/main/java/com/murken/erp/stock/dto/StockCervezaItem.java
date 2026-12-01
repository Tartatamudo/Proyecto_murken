package com.murken.erp.stock.dto;

import com.murken.erp.cervezas.dto.CervezaResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record StockCervezaItem(
        Long id,
        String nombre,
        String estilo,
        BigDecimal stockLitros,
        boolean activo,
        OffsetDateTime updatedAt
) {
    public static StockCervezaItem from(CervezaResponse cerveza) {
        return new StockCervezaItem(
                cerveza.id(),
                cerveza.nombre(),
                cerveza.estilo(),
                cerveza.stockLitros(),
                cerveza.activo(),
                cerveza.updatedAt()
        );
    }
}
