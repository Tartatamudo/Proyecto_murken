package com.murken.erp.ventas.domain;

import java.math.BigDecimal;

public class PrecioTotalInconsistenteException extends RuntimeException {

    private final BigDecimal precioTotalEsperado;
    private final BigDecimal precioTotalEnviado;

    public PrecioTotalInconsistenteException(BigDecimal precioTotalEsperado, BigDecimal precioTotalEnviado) {
        super("El precio total (" + precioTotalEnviado + ") no coincide con la cantidad × precio unitario ("
                + precioTotalEsperado + ", tolerancia ±0.01)");
        this.precioTotalEsperado = precioTotalEsperado;
        this.precioTotalEnviado = precioTotalEnviado;
    }

    public BigDecimal getPrecioTotalEsperado() {
        return precioTotalEsperado;
    }

    public BigDecimal getPrecioTotalEnviado() {
        return precioTotalEnviado;
    }
}
