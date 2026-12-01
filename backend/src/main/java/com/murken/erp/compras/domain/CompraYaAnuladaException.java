package com.murken.erp.compras.domain;

public class CompraYaAnuladaException extends RuntimeException {

    private final Long compraId;

    public CompraYaAnuladaException(Long compraId) {
        super("La compra con id " + compraId + " ya se encuentra anulada");
        this.compraId = compraId;
    }

    public Long getCompraId() {
        return compraId;
    }
}
