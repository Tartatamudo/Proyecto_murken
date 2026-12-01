package com.murken.erp.cervezas.dto;

import com.murken.erp.cervezas.domain.Cerveza;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CervezaResponse(
        Long id,
        String nombre,
        String estilo,
        BigDecimal stockLitros,
        boolean activo,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static CervezaResponse from(Cerveza cerveza) {
        return new CervezaResponse(
                cerveza.getId(),
                cerveza.getNombre(),
                cerveza.getEstilo(),
                cerveza.getStockLitros(),
                cerveza.isActivo(),
                cerveza.getCreatedAt(),
                cerveza.getUpdatedAt()
        );
    }
}
