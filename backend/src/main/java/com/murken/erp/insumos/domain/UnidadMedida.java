package com.murken.erp.insumos.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum UnidadMedida {
    KG("kg"),
    G("g"),
    L("L"),
    ML("mL"),
    UNIDAD("unidad");

    private final String codigo;

    UnidadMedida(String codigo) {
        this.codigo = codigo;
    }

    @JsonValue
    public String getCodigo() {
        return codigo;
    }

    @JsonCreator
    public static UnidadMedida fromCodigo(String value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Unidad de medida inválida: null. Valores permitidos: kg, g, L, mL, unidad");
        }
        for (UnidadMedida unidad : values()) {
            if (unidad.codigo.equals(value)) {
                return unidad;
            }
        }
        throw new IllegalArgumentException(
                "Unidad de medida inválida: '" + value + "'. Valores permitidos: kg, g, L, mL, unidad");
    }
}
