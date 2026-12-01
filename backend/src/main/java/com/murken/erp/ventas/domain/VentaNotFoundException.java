package com.murken.erp.ventas.domain;

public class VentaNotFoundException extends RuntimeException {

    private final Long ventaId;

    public VentaNotFoundException(Long ventaId) {
        super("Venta no encontrada con id: " + ventaId);
        this.ventaId = ventaId;
    }

    public Long getVentaId() {
        return ventaId;
    }
}
