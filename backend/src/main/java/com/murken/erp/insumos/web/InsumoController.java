package com.murken.erp.insumos.web;

import com.murken.erp.insumos.dto.EstadoRequest;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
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
@RequestMapping("/api/insumos")
public class InsumoController {

    private final InsumoService insumoService;

    public InsumoController(InsumoService insumoService) {
        this.insumoService = insumoService;
    }

    @GetMapping
    public List<InsumoResponse> listar(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String q
    ) {
        return insumoService.listar(activo, q);
    }

    @GetMapping("/{id}")
    public InsumoResponse obtenerPorId(@PathVariable Long id) {
        return insumoService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<InsumoResponse> crear(@Valid @RequestBody InsumoRequest request) {
        InsumoResponse creado = insumoService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/insumos/" + creado.id()))
                .body(creado);
    }

    @PutMapping("/{id}")
    public InsumoResponse actualizar(@PathVariable Long id, @Valid @RequestBody InsumoRequest request) {
        return insumoService.actualizar(id, request);
    }

    @PatchMapping("/{id}/estado")
    public InsumoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request) {
        return insumoService.cambiarEstado(id, request.activo());
    }
}
