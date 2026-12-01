package com.murken.erp.dashboard.web;

import com.murken.erp.dashboard.dto.DashboardResponse;
import com.murken.erp.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardResponse obtenerResumen(
            @RequestParam(name = "limiteOperaciones", required = false) Integer limiteOperaciones
    ) {
        return dashboardService.obtenerResumen(limiteOperaciones);
    }
}
