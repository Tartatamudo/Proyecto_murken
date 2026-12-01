package com.murken.erp.recetas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record RecetaRequest(
        @NotBlank(message = "El nombre de la receta es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
        String nombre,

        @NotNull(message = "La cerveza es obligatoria")
        Long cervezaId,

        @NotNull(message = "Los litros de rendimiento son obligatorios")
        @DecimalMin(value = "0.001", message = "Los litros de rendimiento deben ser mayor a 0")
        @Digits(integer = 9, fraction = 3, message = "Los litros de rendimiento deben tener como máximo 9 enteros y 3 decimales")
        BigDecimal litrosRendimiento,

        @NotEmpty(message = "La receta debe incluir al menos un insumo")
        List<@Valid RecetaInsumoRequest> insumos
) {
}
