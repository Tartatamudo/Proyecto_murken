package com.murken.erp.barriles.domain;

public class EmbarriladoNotFoundException extends RuntimeException {

    private final Long embarriladoId;

    public EmbarriladoNotFoundException(Long embarriladoId) {
        super("Embarrilado no encontrado con id: " + embarriladoId);
        this.embarriladoId = embarriladoId;
    }

    public Long getEmbarriladoId() {
        return embarriladoId;
    }
}
