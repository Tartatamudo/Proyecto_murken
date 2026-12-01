package com.murken.erp.barriles.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnularEmbarriladoRequest(
        @NotBlank(message = "El motivo de anulación es obligatorio")
        @Size(max = 255, message = "El motivo de anulación no puede superar los 255 caracteres")
        String motivo
) {
}
