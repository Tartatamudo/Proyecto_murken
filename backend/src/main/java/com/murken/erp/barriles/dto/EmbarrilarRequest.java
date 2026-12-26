package com.murken.erp.barriles.dto;

import com.murken.erp.barriles.domain.CapacidadBarril;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EmbarrilarRequest(
        @NotNull(message = "La cerveza es obligatoria")
        Long cervezaId,
        @NotNull(message = "La capacidad del barril es obligatoria")
        CapacidadBarril capacidadLitros,
        @NotNull(message = "La cantidad de barriles es obligatoria")
        @Min(value = 1, message = "La cantidad de barriles debe ser mayor o igual a 1")
        @Max(value = 10000, message = "La cantidad de barriles no puede superar 10000")
        Integer cantidadBarriles,
        @Size(max = 255, message = "La observación no puede superar los 255 caracteres")
        String observacion
) {
}
