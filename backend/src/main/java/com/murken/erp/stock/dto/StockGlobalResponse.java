package com.murken.erp.stock.dto;

import java.util.List;

public record StockGlobalResponse(
        List<StockInsumoItem> insumos,
        List<StockCervezaItem> cervezas,
        List<StockBarrilItem> barriles
) {
}
