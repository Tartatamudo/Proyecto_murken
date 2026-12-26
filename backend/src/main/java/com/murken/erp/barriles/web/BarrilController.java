package com.murken.erp.barriles.web;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.EstadoEmbarrilado;
import com.murken.erp.barriles.dto.AnularEmbarriladoRequest;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;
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
    public List<EmbarriladoResponse> listarEmbarrilados(
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) EstadoEmbarrilado estado,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta
    ) {
        return barrilService.listarEmbarrilados(
                cervezaId,
                estado,
                parsearFecha(desde, false),
                parsearFecha(hasta, true)
        );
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
