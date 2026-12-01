package com.murken.erp.insumos.dto;

import com.murken.erp.insumos.domain.UnidadMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record InsumoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
        String nombre,

        @NotNull(message = "La unidad de medida es obligatoria")
        UnidadMedida unidadMedida,

        @NotNull(message = "El stock mínimo es obligatorio")
        @DecimalMin(value = "0.000", message = "El stock mínimo no puede ser negativo")
        @Digits(integer = 9, fraction = 3, message = "El stock mínimo debe tener como máximo 9 enteros y 3 decimales")
        BigDecimal stockMinimo
) {
}
