package com.murken.erp.ventas.domain;

public class VentaYaAnuladaException extends RuntimeException {

    private final Long ventaId;

    public VentaYaAnuladaException(Long ventaId) {
        super("La venta " + ventaId + " ya se encuentra anulada");
        this.ventaId = ventaId;
    }

    public Long getVentaId() {
        return ventaId;
    }
}
