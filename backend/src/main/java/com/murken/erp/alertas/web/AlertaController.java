package com.murken.erp.alertas.web;

import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.dto.AlertaResumenResponse;
import com.murken.erp.alertas.dto.FiltroEstadoAlerta;
import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.shared.PaginacionUtils;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<List<AlertaResponse>> listar(
            @RequestParam(defaultValue = "ACTIVA") FiltroEstadoAlerta estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(page, size, Sort.unsorted());
        Page<AlertaResponse> pagina = alertaService.listarPorEstado(estado, pageable);
        return PaginacionUtils.responderPagina(pagina, pagina.getContent());
    }

    @GetMapping("/resumen")
    public AlertaResumenResponse resumen() {
        return new AlertaResumenResponse(alertaService.contarActivas());
    }
}
