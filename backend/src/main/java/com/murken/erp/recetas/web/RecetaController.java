package com.murken.erp.recetas.web;

import com.murken.erp.recetas.dto.EstadoRecetaRequest;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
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
@RequestMapping("/api/recetas")
public class RecetaController {

    private final RecetaService recetaService;

    public RecetaController(RecetaService recetaService) {
        this.recetaService = recetaService;
    }

    @GetMapping
    public List<RecetaResponse> listar(
            @RequestParam(required = false) Boolean activa,
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) String q
    ) {
        return recetaService.listar(activa, cervezaId, q);
    }

    @GetMapping("/{id}")
    public RecetaResponse obtenerPorId(@PathVariable Long id) {
        return recetaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<RecetaResponse> crear(@Valid @RequestBody RecetaRequest request) {
        RecetaResponse creada = recetaService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/recetas/" + creada.id()))
                .body(creada);
    }

    @PutMapping("/{id}")
    public RecetaResponse actualizar(@PathVariable Long id, @Valid @RequestBody RecetaRequest request) {
        return recetaService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public RecetaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRecetaRequest request) {
        return recetaService.cambiarEstado(id, request.activa());
    }
}
