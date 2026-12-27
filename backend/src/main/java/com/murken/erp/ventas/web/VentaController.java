package com.murken.erp.ventas.web;

import com.murken.erp.shared.FechaFiltroParser;
import com.murken.erp.shared.PaginacionUtils;
import com.murken.erp.ventas.domain.EstadoVenta;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.dto.AnularVentaRequest;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.dto.VentaResponse;
import com.murken.erp.ventas.service.VentaService;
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
@RequestMapping("/api/ventas")
public class VentaController {

    private static final Sort ORDEN_DEFAULT = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping
    public ResponseEntity<List<VentaResponse>> listar(
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) TipoVenta tipoVenta,
            @RequestParam(required = false) EstadoVenta estado,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(page, size, ORDEN_DEFAULT);
        Page<VentaResponse> pagina = ventaService.listar(
                cervezaId,
                tipoVenta,
                estado,
                FechaFiltroParser.parsear(desde, false),
                FechaFiltroParser.parsear(hasta, true),
                pageable
        );
        return PaginacionUtils.responderPagina(pagina, pagina.getContent());
    }

    @GetMapping("/{id}")
    public VentaResponse obtenerPorId(@PathVariable Long id) {
        return ventaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<VentaResponse> registrar(@Valid @RequestBody VentaRequest request) {
        VentaResponse creada = ventaService.registrar(request);
        return ResponseEntity
                .created(URI.create("/api/ventas/" + creada.id()))
                .body(creada);
    }

    @PostMapping("/{id}/anular")
    public VentaResponse anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularVentaRequest request
    ) {
        return ventaService.anular(id, request);
    }
}
