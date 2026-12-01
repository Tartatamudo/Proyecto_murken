package com.murken.erp.barriles.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum CapacidadBarril {
    L20(20),
    L30(30),
    L50(50);

    private final int litros;

    CapacidadBarril(int litros) {
        this.litros = litros;
    }

    @JsonValue
    public int getLitros() {
        return litros;
    }

    @JsonCreator
    public static CapacidadBarril fromLitros(int litros) {
        for (CapacidadBarril capacidad : values()) {
            if (capacidad.litros == litros) {
                return capacidad;
            }
        }
        throw new IllegalArgumentException(
                "Capacidad de barril inválida: " + litros + ". Valores permitidos: 20, 30, 50"
        );
    }
}
