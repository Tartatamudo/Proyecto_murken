package com.murken.erp.barriles.domain;

public class BarrilesInsuficientesException extends RuntimeException {

    private final Long cervezaId;
    private final CapacidadBarril capacidadLitros;
    private final int disponibles;
    private final int solicitados;

    public BarrilesInsuficientesException(
            Long cervezaId,
            CapacidadBarril capacidadLitros,
            int disponibles,
            int solicitados
    ) {
        super("Stock insuficiente de barriles llenos de " + capacidadLitros.getLitros()
                + " L para la cerveza " + cervezaId
                + ": disponibles " + disponibles + ", solicitados " + solicitados);
        this.cervezaId = cervezaId;
        this.capacidadLitros = capacidadLitros;
        this.disponibles = disponibles;
        this.solicitados = solicitados;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public CapacidadBarril getCapacidadLitros() {
        return capacidadLitros;
    }

    public int getDisponibles() {
        return disponibles;
    }

    public int getSolicitados() {
        return solicitados;
    }
}
