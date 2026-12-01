package com.murken.erp.barriles.domain;

public class CervezaInactivaBarrilException extends RuntimeException {

    private final Long cervezaId;

    public CervezaInactivaBarrilException(Long cervezaId, String cervezaNombre) {
        super("No se puede embarrilar la cerveza inactiva '" + cervezaNombre + "' (id: " + cervezaId + ")");
        this.cervezaId = cervezaId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }
}
