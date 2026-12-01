package com.murken.erp.cervezas.domain;

public class CervezaNotFoundException extends RuntimeException {

    private final Long cervezaId;

    public CervezaNotFoundException(Long cervezaId) {
        super("Cerveza no encontrada con id: " + cervezaId);
        this.cervezaId = cervezaId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }
}
