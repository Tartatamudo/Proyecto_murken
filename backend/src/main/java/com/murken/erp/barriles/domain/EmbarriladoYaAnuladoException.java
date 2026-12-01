package com.murken.erp.barriles.domain;

public class EmbarriladoYaAnuladoException extends RuntimeException {

    private final Long embarriladoId;

    public EmbarriladoYaAnuladoException(Long embarriladoId) {
        super("El embarrilado " + embarriladoId + " ya se encuentra anulado");
        this.embarriladoId = embarriladoId;
    }

    public Long getEmbarriladoId() {
        return embarriladoId;
    }
}
