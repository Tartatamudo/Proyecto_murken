package com.murken.erp.stock.dto;

import com.murken.erp.insumos.dto.InsumoResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record StockInsumoItem(
        Long id,
        String nombre,
        String unidadMedida,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        boolean activo,
        boolean enAlerta,
        OffsetDateTime updatedAt
) {
    public static StockInsumoItem from(InsumoResponse insumo) {
        return new StockInsumoItem(
                insumo.id(),
                insumo.nombre(),
                insumo.unidadMedida().getCodigo(),
                insumo.stockActual(),
                insumo.stockMinimo(),
                insumo.activo(),
                insumo.enAlerta(),
                insumo.updatedAt()
        );
    }
}
