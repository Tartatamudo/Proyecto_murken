package com.murken.erp.produccion.web;

import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.dto.PrevisualizacionProduccionResponse;
import com.murken.erp.produccion.dto.ProduccionResponse;
import com.murken.erp.produccion.service.ProduccionService;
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
@RequestMapping("/api/producciones")
public class ProduccionController {

    private static final Sort ORDEN_DEFAULT = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    private final ProduccionService produccionService;

    public ProduccionController(ProduccionService produccionService) {
        this.produccionService = produccionService;
    }

    @GetMapping
    public ResponseEntity<List<ProduccionResponse>> listar(
            @RequestParam(required = false) Long recetaId,
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(page, size, ORDEN_DEFAULT);
        Page<ProduccionResponse> pagina = produccionService.listar(
                recetaId,
                cervezaId,
                FechaFiltroParser.parsear(desde, false),
                FechaFiltroParser.parsear(hasta, true),
                pageable
        );
        return PaginacionUtils.responderPagina(pagina, pagina.getContent());
    }

    @GetMapping("/{id}")
    public ProduccionResponse obtenerPorId(@PathVariable Long id) {
        return produccionService.obtenerPorId(id);
    }

    @GetMapping("/previsualizar/{recetaId}")
    public PrevisualizacionProduccionResponse previsualizar(@PathVariable Long recetaId) {
        return produccionService.previsualizar(recetaId);
    }

    @PostMapping("/preparar")
    public ResponseEntity<ProduccionResponse> preparar(@Valid @RequestBody PrepararProduccionRequest request) {
        ProduccionResponse creada = produccionService.preparar(request);
        return ResponseEntity
                .created(URI.create("/api/producciones/" + creada.id()))
                .body(creada);
    }
}
