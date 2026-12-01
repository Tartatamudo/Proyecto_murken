package com.murken.erp.ventas.web;

import com.murken.erp.ventas.domain.EstadoVenta;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.dto.AnularVentaRequest;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.dto.VentaResponse;
import com.murken.erp.ventas.service.VentaService;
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
@RequestMapping("/api/ventas")
public class VentaController {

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
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        OffsetDateTime desdeParsed = parsearFecha(desde, false);
        OffsetDateTime hastaParsed = parsearFecha(hasta, true);
        if (page != null || size != null) {
            int p = page != null ? page : 0;
            int s = size != null ? size : 20;
            Page<VentaResponse> result = ventaService.listarPaginado(
                    cervezaId, tipoVenta, estado, desdeParsed, hastaParsed, p, s
            );
            return ResponseEntity.ok()
                    .header("X-Total-Count", String.valueOf(result.getTotalElements()))
                    .header("X-Total-Pages", String.valueOf(result.getTotalPages()))
                    .body(result.getContent());
        }
        return ResponseEntity.ok(ventaService.listar(
                cervezaId,
                tipoVenta,
                estado,
                desdeParsed,
                hastaParsed
        ));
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
