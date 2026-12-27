package com.murken.erp.barriles.web;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.EstadoEmbarrilado;
import com.murken.erp.barriles.dto.AnularEmbarriladoRequest;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.shared.FechaFiltroParser;
import com.murken.erp.shared.PaginacionUtils;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/barriles")
public class BarrilController {

    private static final Sort ORDEN_DEFAULT = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    private final BarrilService barrilService;

    public BarrilController(BarrilService barrilService) {
        this.barrilService = barrilService;
    }

    @GetMapping("/stock")
    public List<BarrilStockResponse> listarStock(
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) Integer capacidadLitros
    ) {
        CapacidadBarril capacidad = capacidadLitros != null
                ? CapacidadBarril.fromLitros(capacidadLitros)
                : null;
        return barrilService.listarStock(cervezaId, capacidad);
    }

    @GetMapping("/embarrilados")
    public ResponseEntity<List<EmbarriladoResponse>> listarEmbarrilados(
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) EstadoEmbarrilado estado,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(page, size, ORDEN_DEFAULT);
        Page<EmbarriladoResponse> pagina = barrilService.listarEmbarrilados(
                cervezaId,
                estado,
                FechaFiltroParser.parsear(desde, false),
                FechaFiltroParser.parsear(hasta, true),
                pageable
        );
        return PaginacionUtils.responderPagina(pagina, pagina.getContent());
    }

    @GetMapping("/embarrilados/{id}")
    public EmbarriladoResponse obtenerEmbarrilado(@PathVariable Long id) {
        return barrilService.obtenerEmbarriladoPorId(id);
    }

    @PostMapping("/embarrilar")
    public ResponseEntity<EmbarriladoResponse> embarrilar(@Valid @RequestBody EmbarrilarRequest request) {
        EmbarriladoResponse creado = barrilService.embarrilar(request);
        return ResponseEntity
                .created(URI.create("/api/barriles/embarrilados/" + creado.id()))
                .body(creado);
    }

    @PostMapping("/embarrilados/{id}/anular")
    public EmbarriladoResponse anularEmbarrilado(
            @PathVariable Long id,
            @Valid @RequestBody AnularEmbarriladoRequest request
    ) {
        return barrilService.anularEmbarrilado(id, request);
    }
}
