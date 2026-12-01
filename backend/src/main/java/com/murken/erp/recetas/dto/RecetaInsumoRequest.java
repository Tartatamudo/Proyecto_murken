package com.murken.erp.recetas.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record RecetaInsumoRequest(
        @NotNull(message = "El insumo es obligatorio")
        Long insumoId,

        @NotNull(message = "La cantidad del insumo es obligatoria")
        @DecimalMin(value = "0.001", message = "La cantidad del insumo debe ser mayor a 0")
        @Digits(integer = 9, fraction = 3, message = "La cantidad debe tener como máximo 9 enteros y 3 decimales")
        BigDecimal cantidad
) {
}
