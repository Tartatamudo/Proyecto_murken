package com.murken.erp.insumos.domain;

import java.math.BigDecimal;

public record InsumoStockModificadoEvent(
        Long insumoId,
        BigDecimal stockActual,
        BigDecimal stockMinimo
) {
}
