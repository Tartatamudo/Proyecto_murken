package com.murken.erp.cervezas.web;

import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.dto.EstadoRequest;
import com.murken.erp.cervezas.service.CervezaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cervezas")
public class CervezaController {

    private final CervezaService cervezaService;

    public CervezaController(CervezaService cervezaService) {
        this.cervezaService = cervezaService;
    }

    @GetMapping
    public List<CervezaResponse> listar(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q
    ) {
        return cervezaService.listar(activo, q);
    }

    @GetMapping("/{id}")
    public CervezaResponse obtenerPorId(@PathVariable Long id) {
        return cervezaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<CervezaResponse> crear(@Valid @RequestBody CervezaRequest request) {
        CervezaResponse creada = cervezaService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/cervezas/" + creada.id()))
                .body(creada);
    }

    @PutMapping("/{id}")
    public CervezaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CervezaRequest request) {
        return cervezaService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public CervezaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request) {
        return cervezaService.cambiarEstado(id, request.activo());
    }
}
