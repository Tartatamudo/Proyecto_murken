package com.murken.erp.cervezas.domain;

public class CervezaDuplicadaException extends RuntimeException {

    private final String nombre;

    public CervezaDuplicadaException(String nombre) {
        super("Ya existe una cerveza con el nombre: " + nombre);
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
