package com.murken.erp.stock.web;

import com.murken.erp.stock.dto.StockBarrilItem;
import com.murken.erp.stock.dto.StockCervezaItem;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.dto.StockInsumoItem;
import com.murken.erp.stock.service.StockService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public StockGlobalResponse obtenerStockGlobal(
            @RequestParam(required = false) Boolean soloEnAlerta,
            @RequestParam(required = false) Boolean soloActivos,
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) Integer capacidadLitros,
            @RequestParam(required = false) String q
    ) {
        return stockService.obtenerStockGlobal(soloEnAlerta, soloActivos, cervezaId, capacidadLitros, q);
    }

    @GetMapping("/insumos")
    public List<StockInsumoItem> listarInsumos(
            @RequestParam(required = false) Boolean soloEnAlerta,
            @RequestParam(required = false) Boolean soloActivos,
            @RequestParam(required = false) String q
    ) {
        return stockService.listarInsumos(soloEnAlerta, soloActivos, q);
    }

    @GetMapping("/cervezas")
    public List<StockCervezaItem> listarCervezas(
            @RequestParam(required = false) Boolean soloActivos,
            @RequestParam(required = false) String q
    ) {
        return stockService.listarCervezas(soloActivos, q);
    }

    @GetMapping("/barriles")
    public List<StockBarrilItem> listarBarriles(
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) Integer capacidadLitros,
            @RequestParam(required = false) String q
    ) {
        return stockService.listarBarriles(cervezaId, capacidadLitros, q);
    }
}
