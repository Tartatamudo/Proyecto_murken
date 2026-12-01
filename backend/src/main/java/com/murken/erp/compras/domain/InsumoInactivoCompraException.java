package com.murken.erp.compras.domain;

public class InsumoInactivoCompraException extends RuntimeException {

    private final Long insumoId;

    public InsumoInactivoCompraException(Long insumoId, String insumoNombre) {
        super("No se puede registrar una compra para el insumo inactivo '" + insumoNombre + "' (id: " + insumoId + ")");
        this.insumoId = insumoId;
    }

    public Long getInsumoId() {
        return insumoId;
    }
}
