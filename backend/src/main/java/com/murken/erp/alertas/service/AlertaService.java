package com.murken.erp.alertas.service;

import com.murken.erp.alertas.domain.AlertaStock;
import com.murken.erp.alertas.domain.EstadoAlerta;
import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.dto.FiltroEstadoAlerta;
import com.murken.erp.alertas.repository.AlertaRepository;
import com.murken.erp.insumos.domain.InsumoStockModificadoEvent;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AlertaService {

    private final AlertaRepository alertaRepository;
    private final InsumoService insumoService;

    public AlertaService(AlertaRepository alertaRepository, InsumoService insumoService) {
        this.alertaRepository = alertaRepository;
        this.insumoService = insumoService;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void evaluarInsumo(Long insumoId) {
        InsumoResponse insumo = insumoService.obtenerPorId(insumoId);
        Optional<AlertaStock> activa = alertaRepository.findByActivaInsumoId(insumoId);

        if (!insumo.activo()) {
            if (activa.isPresent()) {
                AlertaStock alerta = activa.get();
                alerta.resolver(OffsetDateTime.now(ZoneOffset.UTC));
                alertaRepository.saveAndFlush(alerta);
            }
            return;
        }

        boolean enAlerta = insumo.stockActual().compareTo(insumo.stockMinimo()) <= 0;

        if (enAlerta) {
            if (activa.isPresent()) {
                AlertaStock alerta = activa.get();
                alerta.actualizarValoresMomento(insumo.stockActual(), insumo.stockMinimo());
                alertaRepository.saveAndFlush(alerta);
            } else {
                AlertaStock nueva = AlertaStock.crearActiva(insumoId, insumo.stockActual(), insumo.stockMinimo());
                alertaRepository.saveAndFlush(nueva);
            }
            return;
        }

        if (activa.isPresent()) {
            AlertaStock alerta = activa.get();
            alerta.resolver(OffsetDateTime.now(ZoneOffset.UTC));
            alertaRepository.saveAndFlush(alerta);
        }
    }

    @EventListener
    @Transactional(propagation = Propagation.REQUIRED)
    public void onInsumoStockModificado(InsumoStockModificadoEvent event) {
        evaluarInsumo(event.insumoId());
    }

    public List<AlertaResponse> listarPorEstado(FiltroEstadoAlerta filtro) {
        FiltroEstadoAlerta filtroEfectivo = (filtro != null) ? filtro : FiltroEstadoAlerta.ACTIVA;
        List<AlertaStock> alertas = switch (filtroEfectivo) {
            case ACTIVA -> alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.ACTIVA);
            case RESUELTA -> alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.RESUELTA);
            case TODAS -> alertaRepository.findAllByOrderByCreadaEnDescIdDesc();
        };

        if (alertas.isEmpty()) {
            return List.of();
        }

        Map<Long, InsumoResponse> insumosPorId = insumoService.listar(null, null).stream()
                .collect(Collectors.toMap(InsumoResponse::id, Function.identity()));

        return alertas.stream()
                .map(alerta -> toResponse(alerta, insumosPorId.get(alerta.getInsumoId())))
                .toList();
    }

    public List<AlertaResponse> listarActivas() {
        return listarPorEstado(FiltroEstadoAlerta.ACTIVA);
    }

    public long contarActivas() {
        return alertaRepository.countByEstado(EstadoAlerta.ACTIVA);
    }

    private static AlertaResponse toResponse(AlertaStock alerta, InsumoResponse insumo) {
        return new AlertaResponse(
                alerta.getId(),
                alerta.getInsumoId(),
                insumo != null ? insumo.nombre() : null,
                insumo != null ? insumo.unidadMedida().getCodigo() : null,
                insumo != null && insumo.activo(),
                alerta.getEstado(),
                alerta.getStockActualMomento(),
                alerta.getStockMinimoMomento(),
                insumo != null ? insumo.stockActual() : alerta.getStockActualMomento(),
                insumo != null ? insumo.stockMinimo() : alerta.getStockMinimoMomento(),
                alerta.getCreadaEn(),
                alerta.getResueltaEn()
        );
    }
}
