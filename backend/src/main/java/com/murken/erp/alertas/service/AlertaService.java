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
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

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
                AlertaStock resuelta = alertaRepository.saveAndFlush(alerta);
                log.info("evento=alerta_resuelta alertaId={} insumoId={} motivo=insumo_inactivo",
                        resuelta.getId(), insumoId);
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
                AlertaStock guardada = alertaRepository.saveAndFlush(nueva);
                log.info("evento=alerta_creada alertaId={} insumoId={} stockActual={} stockMinimo={}",
                        guardada.getId(), insumoId, insumo.stockActual(), insumo.stockMinimo());
            }
            return;
        }

        if (activa.isPresent()) {
            AlertaStock alerta = activa.get();
            alerta.resolver(OffsetDateTime.now(ZoneOffset.UTC));
            AlertaStock resuelta = alertaRepository.saveAndFlush(alerta);
            log.info("evento=alerta_resuelta alertaId={} insumoId={}", resuelta.getId(), insumoId);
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

        Set<Long> insumoIds = alertas.stream()
                .map(AlertaStock::getInsumoId)
                .collect(Collectors.toSet());
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);

        return alertas.stream()
                .map(alerta -> toResponse(alerta, insumosPorId.get(alerta.getInsumoId())))
                .toList();
    }

    public Page<AlertaResponse> listarPorEstado(FiltroEstadoAlerta filtro, Pageable pageable) {
        FiltroEstadoAlerta filtroEfectivo = (filtro != null) ? filtro : FiltroEstadoAlerta.ACTIVA;
        Page<AlertaStock> pagina = switch (filtroEfectivo) {
            case ACTIVA -> alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.ACTIVA, pageable);
            case RESUELTA -> alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.RESUELTA, pageable);
            case TODAS -> alertaRepository.findAllByOrderByCreadaEnDescIdDesc(pageable);
        };

        if (pagina.isEmpty()) {
            return pagina.map(alerta -> toResponse(alerta, null));
        }

        Set<Long> insumoIds = pagina.getContent().stream()
                .map(AlertaStock::getInsumoId)
                .collect(Collectors.toSet());
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);

        return pagina.map(alerta -> toResponse(alerta, insumosPorId.get(alerta.getInsumoId())));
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
