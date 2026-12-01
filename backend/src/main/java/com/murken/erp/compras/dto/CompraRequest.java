package com.murken.erp.compras.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CompraRequest(
        @NotNull(message = "El insumo es obligatorio")
        Long insumoId,

        @NotNull(message = "La cantidad es obligatoria")
        @DecimalMin(value = "0.001", message = "La cantidad debe ser mayor a 0")
        @Digits(integer = 9, fraction = 3, message = "La cantidad admite hasta 9 enteros y 3 decimales")
        BigDecimal cantidad,

        @NotNull(message = "El costo unitario es obligatorio")
        @DecimalMin(value = "0.00", message = "El costo unitario no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El costo unitario admite hasta 10 enteros y 2 decimales")
        BigDecimal costoUnitario,

        @NotNull(message = "El costo total es obligatorio")
        @DecimalMin(value = "0.00", message = "El costo total no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El costo total admite hasta 10 enteros y 2 decimales")
        BigDecimal costoTotal,

        @Size(max = 255, message = "La observación no puede superar los 255 caracteres")
        String observacion
) {
}
