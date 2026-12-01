package com.murken.erp.produccion.domain;

public class CervezaInactivaProduccionException extends RuntimeException {

    private final Long cervezaId;

    public CervezaInactivaProduccionException(Long cervezaId, String cervezaNombre) {
        super("No se puede preparar producción para la cerveza inactiva '" + cervezaNombre + "' (id: " + cervezaId + ")");
        this.cervezaId = cervezaId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }
}
