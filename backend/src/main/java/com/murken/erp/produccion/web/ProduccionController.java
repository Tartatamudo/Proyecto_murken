package com.murken.erp.produccion.web;

import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.dto.PrevisualizacionProduccionResponse;
import com.murken.erp.produccion.dto.ProduccionResponse;
import com.murken.erp.produccion.service.ProduccionService;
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
@RequestMapping("/api/producciones")
public class ProduccionController {

    private final ProduccionService produccionService;

    public ProduccionController(ProduccionService produccionService) {
        this.produccionService = produccionService;
    }

    @GetMapping
    public List<ProduccionResponse> listar(
            @RequestParam(required = false) Long recetaId,
            @RequestParam(required = false) Long cervezaId,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta
    ) {
        return produccionService.listar(
                recetaId,
                cervezaId,
                parsearFecha(desde, false),
                parsearFecha(hasta, true)
        );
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
