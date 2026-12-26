package com.murken.erp.ventas.dto;

import com.murken.erp.ventas.domain.TipoVenta;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record VentaRequest(
        @NotNull(message = "La cerveza es obligatoria")
        Long cervezaId,

        @NotNull(message = "El tipo de venta es obligatorio")
        TipoVenta tipoVenta,

        @Digits(integer = 9, fraction = 3, message = "Los litros no pueden superar 9 enteros y 3 decimales")
        BigDecimal litros,

        Integer capacidadBarrilLitros,

        @Max(value = 10000, message = "La cantidad de barriles no puede superar 10000")
        Integer cantidadBarriles,

        @NotNull(message = "El precio unitario es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio unitario no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El precio unitario no puede superar 10 enteros y 2 decimales")
        BigDecimal precioUnitario,

        @NotNull(message = "El precio total es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio total no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El precio total no puede superar 10 enteros y 2 decimales")
        BigDecimal precioTotal,

        @Size(max = 255, message = "La observación no puede superar los 255 caracteres")
        String observacion
) {
}
