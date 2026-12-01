package com.murken.erp.recetas.domain;

public class RecetaDuplicadaException extends RuntimeException {

    private final String nombre;

    public RecetaDuplicadaException(String nombre) {
        super("Ya existe una receta con el nombre: " + nombre);
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
