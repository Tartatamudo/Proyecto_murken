package com.murken.erp.dashboard.dto;

import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.stock.dto.StockGlobalResponse;
import java.util.List;

public record DashboardResponse(
        long totalAlertasActivas,
        List<AlertaResponse> alertasActivas,
        StockGlobalResponse saldos,
        List<KardexMovimientoResponse> operacionesRecientes
) {
}
