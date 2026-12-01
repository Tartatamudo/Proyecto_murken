package com.murken.erp.cervezas.domain;

import java.math.BigDecimal;

public class StockLitrosInsuficienteException extends RuntimeException {

    private final Long cervezaId;
    private final BigDecimal stockLitros;
    private final BigDecimal litrosSolicitados;

    public StockLitrosInsuficienteException(Long cervezaId, BigDecimal stockLitros, BigDecimal litrosSolicitados) {
        super("Stock a granel insuficiente para la cerveza " + cervezaId
                + ": saldo actual " + stockLitros + " L, solicitado " + litrosSolicitados + " L");
        this.cervezaId = cervezaId;
        this.stockLitros = stockLitros;
        this.litrosSolicitados = litrosSolicitados;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public BigDecimal getStockLitros() {
        return stockLitros;
    }

    public BigDecimal getLitrosSolicitados() {
        return litrosSolicitados;
    }
}
