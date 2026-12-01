package com.murken.erp.produccion.domain;

public class RecetaInactivaProduccionException extends RuntimeException {

    private final Long recetaId;

    public RecetaInactivaProduccionException(Long recetaId, String recetaNombre) {
        super("No se puede preparar producción con la receta inactiva '" + recetaNombre + "' (id: " + recetaId + ")");
        this.recetaId = recetaId;
    }

    public Long getRecetaId() {
        return recetaId;
    }
}
