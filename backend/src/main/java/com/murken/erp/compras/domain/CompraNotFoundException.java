package com.murken.erp.compras.domain;

public class CompraNotFoundException extends RuntimeException {

    private final Long compraId;

    public CompraNotFoundException(Long compraId) {
        super("Compra no encontrada con id: " + compraId);
        this.compraId = compraId;
    }

    public Long getCompraId() {
        return compraId;
    }
}
