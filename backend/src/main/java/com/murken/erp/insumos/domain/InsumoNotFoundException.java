package com.murken.erp.insumos.domain;

public class InsumoNotFoundException extends RuntimeException {

    private final Long insumoId;

    public InsumoNotFoundException(Long insumoId) {
        super("Insumo no encontrado con id: " + insumoId);
        this.insumoId = insumoId;
    }

    public Long getInsumoId() {
        return insumoId;
    }
}
