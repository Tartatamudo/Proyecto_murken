package com.murken.erp.alertas.web;

import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.dto.AlertaResumenResponse;
import com.murken.erp.alertas.dto.FiltroEstadoAlerta;
import com.murken.erp.alertas.service.AlertaService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public List<AlertaResponse> listar(@RequestParam(defaultValue = "ACTIVA") FiltroEstadoAlerta estado) {
        return alertaService.listarPorEstado(estado);
    }

    @GetMapping("/resumen")
    public AlertaResumenResponse resumen() {
        return new AlertaResumenResponse(alertaService.contarActivas());
    }
}
