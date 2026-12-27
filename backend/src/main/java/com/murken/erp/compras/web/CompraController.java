package com.murken.erp.compras.web;

import com.murken.erp.compras.domain.EstadoCompra;
import com.murken.erp.compras.dto.AnularCompraRequest;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.dto.CompraResponse;
import com.murken.erp.compras.service.CompraService;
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
@RequestMapping("/api/compras")
public class CompraController {

    private static final Sort ORDEN_DEFAULT = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @GetMapping
    public ResponseEntity<List<CompraResponse>> listar(
            @RequestParam(required = false) Long insumoId,
            @RequestParam(required = false) EstadoCompra estado,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(page, size, ORDEN_DEFAULT);
        Page<CompraResponse> pagina = compraService.listar(
                insumoId,
                estado,
                FechaFiltroParser.parsear(desde, false),
                FechaFiltroParser.parsear(hasta, true),
                pageable
        );
        return PaginacionUtils.responderPagina(pagina, pagina.getContent());
    }

    @GetMapping("/{id}")
    public CompraResponse obtenerPorId(@PathVariable Long id) {
        return compraService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<CompraResponse> registrar(@Valid @RequestBody CompraRequest request) {
        CompraResponse creada = compraService.registrar(request);
        return ResponseEntity
                .created(URI.create("/api/compras/" + creada.id()))
                .body(creada);
    }

    @PostMapping("/{id}/anular")
    public CompraResponse anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularCompraRequest request
    ) {
        return compraService.anular(id, request);
    }
}
