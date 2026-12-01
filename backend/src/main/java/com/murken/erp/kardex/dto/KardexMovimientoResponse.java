package com.murken.erp.kardex.dto;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record KardexMovimientoResponse(
        Long id,
        OffsetDateTime fecha,
        ItemTipoKardex itemTipo,
        Long insumoId,
        Long cervezaId,
        Long barrilStockId,
        Integer capacidadBarrilLitros,
        String itemNombre,
        String unidadMedida,
        TipoMovimientoKardex tipoMovimiento,
        OrigenMovimientoKardex origenTipo,
        Long origenId,
        BigDecimal cantidad,
        BigDecimal saldoResultante,
        String descripcion
) {
}
