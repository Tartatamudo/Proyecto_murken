package com.murken.erp.insumos.domain;

import java.math.BigDecimal;

public class StockInsuficienteException extends RuntimeException {

    private final Long insumoId;
    private final BigDecimal stockActual;
    private final BigDecimal cantidadSolicitada;

    public StockInsuficienteException(Long insumoId, BigDecimal stockActual, BigDecimal cantidadSolicitada) {
        super("Stock insuficiente para el insumo " + insumoId
                + ": saldo actual " + stockActual + ", solicitado " + cantidadSolicitada);
        this.insumoId = insumoId;
        this.stockActual = stockActual;
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public BigDecimal getStockActual() {
        return stockActual;
    }

    public BigDecimal getCantidadSolicitada() {
        return cantidadSolicitada;
    }
}
