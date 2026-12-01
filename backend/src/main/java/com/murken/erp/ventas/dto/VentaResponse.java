package com.murken.erp.ventas.dto;

import com.murken.erp.ventas.domain.EstadoVenta;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.domain.Venta;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record VentaResponse(
        Long id,
        Long cervezaId,
        String cervezaNombre,
        TipoVenta tipoVenta,
        Long barrilStockId,
        Integer capacidadBarrilLitros,
        Integer cantidadBarriles,
        BigDecimal litros,
        BigDecimal precioUnitario,
        BigDecimal precioTotal,
        EstadoVenta estado,
        OffsetDateTime fecha,
        String observacion,
        OffsetDateTime anuladaEn,
        String motivoAnulacion,
        BigDecimal stockLitrosResultante,
        Integer cantidadBarrilesResultante,
        OffsetDateTime createdAt
) {
    public static VentaResponse from(
            Venta venta,
            String cervezaNombre,
            BigDecimal stockLitrosResultante,
            Integer cantidadBarrilesResultante
    ) {
        return new VentaResponse(
                venta.getId(),
                venta.getCervezaId(),
                cervezaNombre,
                venta.getTipoVenta(),
                venta.getBarrilStockId(),
                venta.getCapacidadBarrilLitros(),
                venta.getCantidadBarriles(),
                venta.getLitros(),
                venta.getPrecioUnitario(),
                venta.getPrecioTotal(),
                venta.getEstado(),
                venta.getFecha(),
                venta.getObservacion(),
                venta.getAnuladaEn(),
                venta.getMotivoAnulacion(),
                stockLitrosResultante,
                cantidadBarrilesResultante,
                venta.getCreatedAt()
        );
    }
}
