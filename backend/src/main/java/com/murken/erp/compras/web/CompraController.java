package com.murken.erp.compras.web;

import com.murken.erp.compras.domain.EstadoCompra;
import com.murken.erp.compras.dto.AnularCompraRequest;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.dto.CompraResponse;
import com.murken.erp.compras.service.CompraService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.data.domain.Page;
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
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        OffsetDateTime desdeParsed = parsearFecha(desde, false);
        OffsetDateTime hastaParsed = parsearFecha(hasta, true);
        if (page != null || size != null) {
            int p = page != null ? page : 0;
            int s = size != null ? size : 20;
            Page<CompraResponse> result = compraService.listarPaginado(
                    insumoId, estado, desdeParsed, hastaParsed, p, s
            );
            return ResponseEntity.ok()
                    .header("X-Total-Count", String.valueOf(result.getTotalElements()))
                    .header("X-Total-Pages", String.valueOf(result.getTotalPages()))
                    .body(result.getContent());
        }
        return ResponseEntity.ok(compraService.listar(
                insumoId,
                estado,
                desdeParsed,
                hastaParsed
        ));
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

    private static OffsetDateTime parsearFecha(String valor, boolean finDeDia) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        try {
            LocalDate fecha = LocalDate.parse(limpio);
            return finDeDia
                    ? fecha.atTime(LocalTime.MAX).atOffset(ZoneOffset.UTC)
                    : fecha.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
        } catch (DateTimeParseException ignored) {
            // Intentar formato ISO-8601 completo con zona horaria
        }
        try {
            return OffsetDateTime.parse(limpio);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Formato de fecha inválido: '" + limpio + "'. Use ISO-8601 o YYYY-MM-DD"
            );
        }
    }
}
