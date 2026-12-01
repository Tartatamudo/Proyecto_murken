package com.murken.erp.compras.domain;

import java.math.BigDecimal;

public class CostoTotalInconsistenteException extends RuntimeException {

    private final BigDecimal costoTotalEsperado;
    private final BigDecimal costoTotalEnviado;

    public CostoTotalInconsistenteException(BigDecimal costoTotalEsperado, BigDecimal costoTotalEnviado) {
        super("El costo total (" + costoTotalEnviado + ") no coincide con cantidad × costo unitario ("
                + costoTotalEsperado + ", tolerancia ±0.01)");
        this.costoTotalEsperado = costoTotalEsperado;
        this.costoTotalEnviado = costoTotalEnviado;
    }

    public BigDecimal getCostoTotalEsperado() {
        return costoTotalEsperado;
    }

    public BigDecimal getCostoTotalEnviado() {
        return costoTotalEnviado;
    }
}
