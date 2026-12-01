package com.murken.erp.recetas.domain;

public class RecetaNotFoundException extends RuntimeException {

    private final Long recetaId;

    public RecetaNotFoundException(Long recetaId) {
        super("Receta no encontrada con id: " + recetaId);
        this.recetaId = recetaId;
    }

    public Long getRecetaId() {
        return recetaId;
    }
}
