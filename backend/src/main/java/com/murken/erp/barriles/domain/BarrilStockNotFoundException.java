package com.murken.erp.barriles.domain;

public class BarrilStockNotFoundException extends RuntimeException {

    private final Long barrilStockId;
    private final Long cervezaId;
    private final CapacidadBarril capacidadLitros;

    public BarrilStockNotFoundException(Long barrilStockId) {
        super("Stock de barriles no encontrado con id: " + barrilStockId);
        this.barrilStockId = barrilStockId;
        this.cervezaId = null;
        this.capacidadLitros = null;
    }

    public BarrilStockNotFoundException(Long cervezaId, CapacidadBarril capacidadLitros) {
        super("Stock de barriles no encontrado para la cerveza " + cervezaId
                + " y capacidad " + capacidadLitros.getLitros() + " L");
        this.barrilStockId = null;
        this.cervezaId = cervezaId;
        this.capacidadLitros = capacidadLitros;
    }

    public Long getBarrilStockId() {
        return barrilStockId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public CapacidadBarril getCapacidadLitros() {
        return capacidadLitros;
    }
}
