package com.murken.erp.produccion.domain;

public class ProduccionNotFoundException extends RuntimeException {

    private final Long produccionId;

    public ProduccionNotFoundException(Long produccionId) {
        super("Producción no encontrada con id: " + produccionId);
        this.produccionId = produccionId;
    }

    public Long getProduccionId() {
        return produccionId;
    }
}
