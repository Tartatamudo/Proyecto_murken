package com.murken.erp.insumos.domain;

public class InsumoDuplicadoException extends RuntimeException {

    private final String nombre;

    public InsumoDuplicadoException(String nombre) {
        super("Ya existe un insumo con el nombre: " + nombre);
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
