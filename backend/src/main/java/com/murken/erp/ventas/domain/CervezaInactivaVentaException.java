package com.murken.erp.ventas.domain;

public class CervezaInactivaVentaException extends RuntimeException {

    private final Long cervezaId;

    public CervezaInactivaVentaException(Long cervezaId, String cervezaNombre) {
        super("No se puede registrar venta para la cerveza inactiva '" + cervezaNombre + "' (id: " + cervezaId + ")");
        this.cervezaId = cervezaId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }
}
