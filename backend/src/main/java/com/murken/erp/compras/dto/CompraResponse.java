package com.murken.erp.compras.dto;

import com.murken.erp.compras.domain.Compra;
import com.murken.erp.compras.domain.EstadoCompra;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CompraResponse(
        Long id,
        Long insumoId,
        String insumoNombre,
        String unidadMedida,
        BigDecimal cantidad,
        BigDecimal costoUnitario,
        BigDecimal costoTotal,
        EstadoCompra estado,
        OffsetDateTime fecha,
        String observacion,
        OffsetDateTime anuladaEn,
        String motivoAnulacion,
        BigDecimal stockResultante,
        OffsetDateTime createdAt
) {
    public static CompraResponse from(
            Compra compra,
            String insumoNombre,
            String unidadMedida,
            BigDecimal stockResultante
    ) {
        return new CompraResponse(
                compra.getId(),
                compra.getInsumoId(),
                insumoNombre,
                unidadMedida,
                compra.getCantidad(),
                compra.getCostoUnitario(),
                compra.getCostoTotal(),
                compra.getEstado(),
                compra.getFecha(),
                compra.getObservacion(),
                compra.getAnuladaEn(),
                compra.getMotivoAnulacion(),
                stockResultante,
                compra.getCreatedAt()
        );
    }
}
