package com.murken.erp.produccion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PrepararProduccionRequest(
        @NotNull(message = "La receta es obligatoria")
        Long recetaId,
        @Size(max = 255, message = "La observación no puede superar los 255 caracteres")
        String observacion
) {
}
