package com.murken.erp.recetas.dto;

import jakarta.validation.constraints.NotNull;

public record EstadoRecetaRequest(
        @NotNull(message = "El estado activa es obligatorio")
        Boolean activa
) {
}
