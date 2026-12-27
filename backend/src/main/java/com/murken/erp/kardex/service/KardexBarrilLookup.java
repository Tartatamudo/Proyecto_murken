package com.murken.erp.kardex.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * SPI implementado por {@code barriles} para resolver metadatos y filtros de barriles
 * en {@code kardex} sin hacer SQL JOIN directo a {@code barriles_stock} ni crear ciclos.
 */
public interface KardexBarrilLookup {

    record KardexBarrilInfo(
            Long barrilStockId,
            Long cervezaId,
            String cervezaNombre,
            Integer capacidadLitros
    ) {
    }

    Map<Long, KardexBarrilInfo> obtenerTodos();

    Map<Long, KardexBarrilInfo> obtenerPorIds(Collection<Long> barrilStockIds);

    List<Long> buscarBarrilStockIds(Long cervezaId, Integer capacidadLitros);
}
