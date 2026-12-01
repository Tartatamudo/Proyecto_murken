package com.murken.erp.kardex.dto;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import java.time.OffsetDateTime;

public record KardexFiltro(
        ItemTipoKardex itemTipo,
        Long insumoId,
        Long cervezaId,
        Integer capacidadBarrilLitros,
        TipoMovimientoKardex tipoMovimiento,
        OrigenMovimientoKardex origenTipo,
        OffsetDateTime desde,
        OffsetDateTime hasta
) {
}
