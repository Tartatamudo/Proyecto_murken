package com.murken.erp.dashboard.service;

import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.dashboard.dto.DashboardResponse;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.service.StockService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class DashboardService {

    public static final int DEFAULT_LIMITE_OPERACIONES = 10;
    public static final int MIN_LIMITE_OPERACIONES = 1;
    public static final int MAX_LIMITE_OPERACIONES = 50;

    private final AlertaService alertaService;
    private final StockService stockService;
    private final KardexService kardexService;

    public DashboardService(
            AlertaService alertaService,
            StockService stockService,
            KardexService kardexService
    ) {
        this.alertaService = alertaService;
        this.stockService = stockService;
        this.kardexService = kardexService;
    }

    public DashboardResponse obtenerResumen() {
        return obtenerResumen(DEFAULT_LIMITE_OPERACIONES);
    }

    public DashboardResponse obtenerResumen(Integer limiteOperaciones) {
        int limite = limiteOperaciones != null ? limiteOperaciones : DEFAULT_LIMITE_OPERACIONES;
        if (limite < MIN_LIMITE_OPERACIONES || limite > MAX_LIMITE_OPERACIONES) {
            throw new IllegalArgumentException("El parámetro 'limiteOperaciones' debe estar entre 1 y 50");
        }

        List<AlertaResponse> alertasActivas = alertaService.listarActivas();
        StockGlobalResponse saldos = stockService.obtenerStockGlobal();
        List<KardexMovimientoResponse> operacionesRecientes = kardexService.listarRecientes(limite);

        return new DashboardResponse(
                alertasActivas.size(),
                alertasActivas,
                saldos,
                operacionesRecientes
        );
    }
}
