package com.murken.erp.stock.service;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.stock.dto.StockBarrilItem;
import com.murken.erp.stock.dto.StockCervezaItem;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.dto.StockInsumoItem;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StockService {

    private final InsumoService insumoService;
    private final CervezaService cervezaService;
    private final BarrilService barrilService;

    public StockService(
            InsumoService insumoService,
            CervezaService cervezaService,
            BarrilService barrilService
    ) {
        this.insumoService = insumoService;
        this.cervezaService = cervezaService;
        this.barrilService = barrilService;
    }

    public StockGlobalResponse obtenerStockGlobal() {
        return obtenerStockGlobal(null, null, null, null, null);
    }

    public StockGlobalResponse obtenerStockGlobal(
            Boolean soloEnAlerta,
            Boolean soloActivos,
            Long cervezaId,
            Integer capacidadLitros,
            String q
    ) {
        return new StockGlobalResponse(
                listarInsumos(soloEnAlerta, soloActivos, q),
                listarCervezas(soloActivos, q),
                listarBarriles(cervezaId, capacidadLitros, q, soloActivos)
        );
    }

    public List<StockInsumoItem> listarInsumos(Boolean soloEnAlerta, Boolean soloActivos, String q) {
        Boolean filtroActivo = Boolean.TRUE.equals(soloActivos) ? Boolean.TRUE : null;
        List<StockInsumoItem> items = insumoService.listar(filtroActivo, q).stream()
                .map(StockInsumoItem::from)
                .toList();
        if (Boolean.TRUE.equals(soloEnAlerta)) {
            return items.stream()
                    .filter(StockInsumoItem::enAlerta)
                    .toList();
        }
        return items;
    }

    public List<StockCervezaItem> listarCervezas(Boolean soloActivos, String q) {
        Boolean filtroActivo = Boolean.TRUE.equals(soloActivos) ? Boolean.TRUE : null;
        return cervezaService.listar(filtroActivo, q).stream()
                .map(StockCervezaItem::from)
                .toList();
    }

    public List<StockBarrilItem> listarBarriles(Long cervezaId, Integer capacidadLitros, String q) {
        return listarBarriles(cervezaId, capacidadLitros, q, null);
    }

    public List<StockBarrilItem> listarBarriles(
            Long cervezaId,
            Integer capacidadLitros,
            String q,
            Boolean soloActivos
    ) {
        CapacidadBarril capacidad = capacidadLitros != null
                ? CapacidadBarril.fromLitros(capacidadLitros)
                : null;
        List<StockBarrilItem> items = barrilService.listarStock(cervezaId, capacidad).stream()
                .map(StockBarrilItem::from)
                .toList();
        if (Boolean.TRUE.equals(soloActivos)) {
            Set<Long> cervezasActivasIds = cervezaService.listar(Boolean.TRUE, null).stream()
                    .map(CervezaResponse::id)
                    .collect(Collectors.toSet());
            items = items.stream()
                    .filter(item -> cervezasActivasIds.contains(item.cervezaId()))
                    .toList();
        }
        if (q == null || q.isBlank()) {
            return items;
        }
        String termino = q.trim().toLowerCase(Locale.ROOT);
        return items.stream()
                .filter(item -> item.cervezaNombre() != null
                        && item.cervezaNombre().toLowerCase(Locale.ROOT).contains(termino))
                .toList();
    }
}
