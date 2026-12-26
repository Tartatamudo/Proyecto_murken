package com.murken.erp.insumos.domain;

public class UnidadMedidaInmutableException extends RuntimeException {

    private final Long insumoId;

    public UnidadMedidaInmutableException(Long insumoId, String motivo) {
        super("No se puede cambiar la unidad de medida del insumo #" + insumoId + ": " + motivo);
        this.insumoId = insumoId;
    }

    public Long getInsumoId() {
        return insumoId;
    }
}
