package com.murken.erp.barriles.service;

import com.murken.erp.barriles.domain.BarrilStock;
import com.murken.erp.barriles.domain.BarrilStockNotFoundException;
import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.CervezaInactivaBarrilException;
import com.murken.erp.barriles.domain.Embarrilado;
import com.murken.erp.barriles.domain.EmbarriladoNotFoundException;
import com.murken.erp.barriles.domain.EmbarriladoYaAnuladoException;
import com.murken.erp.barriles.domain.EstadoEmbarrilado;
import com.murken.erp.barriles.dto.AnularEmbarriladoRequest;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.repository.BarrilStockRepository;
import com.murken.erp.barriles.repository.EmbarriladoRepository;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.CurrentActorProvider;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BarrilService {

    private static final Logger log = LoggerFactory.getLogger(BarrilService.class);
    private static final int MAX_DESCRIPCION_KARDEX = 255;

    private final BarrilStockRepository barrilStockRepository;
    private final EmbarriladoRepository embarriladoRepository;
    private final CervezaService cervezaService;
    private final KardexService kardexService;
    private final CurrentActorProvider currentActorProvider;

    public BarrilService(
            BarrilStockRepository barrilStockRepository,
            EmbarriladoRepository embarriladoRepository,
            CervezaService cervezaService,
            KardexService kardexService,
            CurrentActorProvider currentActorProvider
    ) {
        this.barrilStockRepository = barrilStockRepository;
        this.embarriladoRepository = embarriladoRepository;
        this.cervezaService = cervezaService;
        this.kardexService = kardexService;
        this.currentActorProvider = currentActorProvider;
    }

    public List<BarrilStockResponse> listarStock(Long cervezaId, CapacidadBarril capacidadLitros) {
        Specification<BarrilStock> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cervezaId != null) {
                predicates.add(cb.equal(root.get("cervezaId"), cervezaId));
            }
            if (capacidadLitros != null) {
                predicates.add(cb.equal(root.get("capacidadLitros"), capacidadLitros));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Sort orden = Sort.by(Sort.Order.asc("cervezaId"), Sort.Order.asc("capacidadLitros"));
        List<BarrilStock> stock = barrilStockRepository.findAll(spec, orden);
        if (stock.isEmpty()) {
            return List.of();
        }

        Map<Long, String> cervezasPorId = cargarNombresCerveza(
                stock.stream().map(BarrilStock::getCervezaId).collect(Collectors.toSet())
        );
        return stock.stream()
                .map(item -> BarrilStockResponse.from(item, cervezasPorId.get(item.getCervezaId())))
                .toList();
    }

    public List<BarrilStockResponse> listarStockPorCervezas(
            Collection<Long> cervezaIds,
            CapacidadBarril capacidadLitros
    ) {
        if (cervezaIds == null || cervezaIds.isEmpty()) {
            return List.of();
        }
        Specification<BarrilStock> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("cervezaId").in(cervezaIds));
            if (capacidadLitros != null) {
                predicates.add(cb.equal(root.get("capacidadLitros"), capacidadLitros));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Sort orden = Sort.by(Sort.Order.asc("cervezaId"), Sort.Order.asc("capacidadLitros"));
        List<BarrilStock> stock = barrilStockRepository.findAll(spec, orden);
        if (stock.isEmpty()) {
            return List.of();
        }
        Map<Long, String> cervezasPorId = cargarNombresCerveza(
                stock.stream().map(BarrilStock::getCervezaId).collect(Collectors.toSet())
        );
        return stock.stream()
                .map(item -> BarrilStockResponse.from(item, cervezasPorId.get(item.getCervezaId())))
                .toList();
    }

    public List<EmbarriladoResponse> listarEmbarrilados(
            Long cervezaId,
            EstadoEmbarrilado estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Embarrilado> spec = construirSpecificationEmbarrilados(cervezaId, estado, desde, hasta);
        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Embarrilado> embarrilados = embarriladoRepository.findAll(spec, orden);
        if (embarrilados.isEmpty()) {
            return List.of();
        }

        Map<Long, String> cervezasPorId = cargarNombresCerveza(
                embarrilados.stream().map(Embarrilado::getCervezaId).collect(Collectors.toSet())
        );
        return embarrilados.stream()
                .map(item -> EmbarriladoResponse.from(item, cervezasPorId.get(item.getCervezaId()), null, null))
                .toList();
    }

    public Page<EmbarriladoResponse> listarEmbarrilados(
            Long cervezaId,
            EstadoEmbarrilado estado,
            OffsetDateTime desde,
            OffsetDateTime hasta,
            Pageable pageable
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Embarrilado> spec = construirSpecificationEmbarrilados(cervezaId, estado, desde, hasta);
        Page<Embarrilado> pagina = embarriladoRepository.findAll(spec, pageable);
        if (pagina.isEmpty()) {
            return pagina.map(item -> EmbarriladoResponse.from(item, null, null, null));
        }

        Map<Long, String> cervezasPorId = cargarNombresCerveza(
                pagina.getContent().stream().map(Embarrilado::getCervezaId).collect(Collectors.toSet())
        );
        return pagina.map(item -> EmbarriladoResponse.from(item, cervezasPorId.get(item.getCervezaId()), null, null));
    }

    private Specification<Embarrilado> construirSpecificationEmbarrilados(
            Long cervezaId,
            EstadoEmbarrilado estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cervezaId != null) {
                predicates.add(cb.equal(root.get("cervezaId"), cervezaId));
            }
            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }
            if (desde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            }
            if (hasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    public EmbarriladoResponse obtenerEmbarriladoPorId(Long id) {
        Embarrilado embarrilado = embarriladoRepository.findById(id)
                .orElseThrow(() -> new EmbarriladoNotFoundException(id));
        CervezaResponse cerveza = cervezaService.obtenerPorId(embarrilado.getCervezaId());
        return EmbarriladoResponse.from(embarrilado, cerveza.nombre(), null, null);
    }

    @Transactional
    public EmbarriladoResponse embarrilar(EmbarrilarRequest request) {
        Objects.requireNonNull(request, "La solicitud de embarrilado es obligatoria");
        if (request.cervezaId() == null) {
            throw new IllegalArgumentException("La cerveza es obligatoria");
        }
        if (request.capacidadLitros() == null) {
            throw new IllegalArgumentException("La capacidad del barril es obligatoria");
        }
        if (request.cantidadBarriles() == null || request.cantidadBarriles() <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles debe ser mayor a 0");
        }

        CervezaResponse cerveza = cervezaService.obtenerBloqueada(request.cervezaId());
        if (!cerveza.activo()) {
            throw new CervezaInactivaBarrilException(cerveza.id(), cerveza.nombre());
        }

        BigDecimal litrosTotales = BigDecimal.valueOf((long) request.capacidadLitros().getLitros() * request.cantidadBarriles())
                .setScale(3, RoundingMode.HALF_UP);

        CervezaResponse cervezaActualizada = cervezaService.descontarStockLitros(cerveza.id(), litrosTotales);

        BarrilStock barrilStock = barrilStockRepository
                .findByCervezaIdAndCapacidadLitrosForUpdate(cerveza.id(), request.capacidadLitros())
                .orElseGet(() -> barrilStockRepository.saveAndFlush(
                        new BarrilStock(cerveza.id(), request.capacidadLitros())
                ));

        barrilStock.sumarLlenos(request.cantidadBarriles());
        barrilStock = barrilStockRepository.saveAndFlush(barrilStock);

        Embarrilado nuevoEmbarrilado = new Embarrilado(
                cerveza.id(),
                barrilStock.getId(),
                request.capacidadLitros(),
                request.cantidadBarriles(),
                litrosTotales,
                request.observacion()
        );
        nuevoEmbarrilado.setCreatedBy(currentActorProvider.currentActor());
        Embarrilado guardado = embarriladoRepository.saveAndFlush(nuevoEmbarrilado);

        kardexService.registrarSalidaCerveza(
                cerveza.id(),
                OrigenMovimientoKardex.EMBARRILADO,
                guardado.getId(),
                litrosTotales,
                cervezaActualizada.stockLitros(),
                construirDescripcionEmbarriladoCerveza(guardado, cervezaActualizada)
        );
        kardexService.registrarEntradaBarril(
                barrilStock.getId(),
                OrigenMovimientoKardex.EMBARRILADO,
                guardado.getId(),
                BigDecimal.valueOf(request.cantidadBarriles()),
                BigDecimal.valueOf(barrilStock.getCantidadLlenos()),
                construirDescripcionEmbarriladoBarril(guardado, cervezaActualizada)
        );
        log.info(
                "evento=embarrilado_registrado embarriladoId={} cervezaId={} capacidadLitros={} cantidadBarriles={} actor={}",
                guardado.getId(),
                guardado.getCervezaId(),
                guardado.getCapacidadLitros().getLitros(),
                guardado.getCantidadBarriles(),
                guardado.getCreatedBy()
        );

        return EmbarriladoResponse.from(
                guardado,
                cervezaActualizada.nombre(),
                cervezaActualizada.stockLitros(),
                barrilStock.getCantidadLlenos()
        );
    }

    @Transactional
    public EmbarriladoResponse anularEmbarrilado(Long id, AnularEmbarriladoRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("El identificador del embarrilado es obligatorio");
        }
        Objects.requireNonNull(request, "La solicitud de anulación es obligatoria");

        Embarrilado embarrilado = embarriladoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EmbarriladoNotFoundException(id));

        if (embarrilado.getEstado() == EstadoEmbarrilado.ANULADO) {
            throw new EmbarriladoYaAnuladoException(id);
        }

        cervezaService.obtenerBloqueada(embarrilado.getCervezaId());

        BarrilStock barrilStock = barrilStockRepository.findByIdForUpdate(embarrilado.getBarrilStockId())
                .orElseThrow(() -> new BarrilStockNotFoundException(embarrilado.getBarrilStockId()));

        barrilStock.descontarLlenos(embarrilado.getCantidadBarriles());
        barrilStock = barrilStockRepository.saveAndFlush(barrilStock);

        CervezaResponse cervezaActualizada = cervezaService.aumentarStockLitros(
                embarrilado.getCervezaId(),
                embarrilado.getLitrosTotales()
        );

        embarrilado.anular(request.motivo().trim(), OffsetDateTime.now(ZoneOffset.UTC));
        embarrilado.setAnuladoPor(currentActorProvider.currentActor());
        Embarrilado anulado = embarriladoRepository.saveAndFlush(embarrilado);

        kardexService.registrarSalidaBarril(
                barrilStock.getId(),
                OrigenMovimientoKardex.ANULACION_EMBARRILADO,
                anulado.getId(),
                BigDecimal.valueOf(anulado.getCantidadBarriles()),
                BigDecimal.valueOf(barrilStock.getCantidadLlenos()),
                construirDescripcionAnulacionBarril(anulado)
        );
        kardexService.registrarEntradaCerveza(
                anulado.getCervezaId(),
                OrigenMovimientoKardex.ANULACION_EMBARRILADO,
                anulado.getId(),
                anulado.getLitrosTotales(),
                cervezaActualizada.stockLitros(),
                construirDescripcionAnulacionCerveza(anulado, cervezaActualizada)
        );
        log.info(
                "evento=embarrilado_anulado embarriladoId={} cervezaId={} cantidadBarriles={} actor={}",
                anulado.getId(),
                anulado.getCervezaId(),
                anulado.getCantidadBarriles(),
                anulado.getAnuladoPor()
        );

        return EmbarriladoResponse.from(
                anulado,
                cervezaActualizada.nombre(),
                cervezaActualizada.stockLitros(),
                barrilStock.getCantidadLlenos()
        );
    }

    @Transactional
    public BarrilStockResponse descontarBarrilesLlenos(
            Long cervezaId,
            CapacidadBarril capacidadLitros,
            int cantidadBarriles
    ) {
        if (cervezaId == null) {
            throw new IllegalArgumentException("La cerveza es obligatoria");
        }
        if (capacidadLitros == null) {
            throw new IllegalArgumentException("La capacidad del barril es obligatoria");
        }
        if (cantidadBarriles <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles a descontar debe ser mayor a 0");
        }

        BarrilStock barrilStock = barrilStockRepository
                .findByCervezaIdAndCapacidadLitrosForUpdate(cervezaId, capacidadLitros)
                .orElseThrow(() -> new BarrilesInsuficientesException(
                        cervezaId,
                        capacidadLitros,
                        0,
                        cantidadBarriles
                ));

        barrilStock.descontarLlenos(cantidadBarriles);
        BarrilStock guardado = barrilStockRepository.saveAndFlush(barrilStock);
        CervezaResponse cerveza = cervezaService.obtenerPorId(cervezaId);
        return BarrilStockResponse.from(guardado, cerveza.nombre());
    }

    @Transactional
    public BarrilStockResponse devolverBarrilesLlenos(Long barrilStockId, int cantidadBarriles) {
        if (barrilStockId == null) {
            throw new IllegalArgumentException("El stock de barril es obligatorio");
        }
        if (cantidadBarriles <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles a devolver debe ser mayor a 0");
        }

        BarrilStock barrilStock = barrilStockRepository.findByIdForUpdate(barrilStockId)
                .orElseThrow(() -> new BarrilStockNotFoundException(barrilStockId));

        barrilStock.sumarLlenos(cantidadBarriles);
        BarrilStock guardado = barrilStockRepository.saveAndFlush(barrilStock);
        CervezaResponse cerveza = cervezaService.obtenerPorId(guardado.getCervezaId());
        return BarrilStockResponse.from(guardado, cerveza.nombre());
    }

    private Map<Long, String> cargarNombresCerveza(Set<Long> cervezaIds) {
        return cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));
    }

    private static String construirDescripcionEmbarriladoCerveza(Embarrilado embarrilado, CervezaResponse cerveza) {
        String base = "Embarrilado #" + embarrilado.getId()
                + " - " + cerveza.nombre()
                + " (" + embarrilado.getCantidadBarriles()
                + " x " + embarrilado.getCapacidadLitros().getLitros() + " L = "
                + embarrilado.getLitrosTotales() + " L)";
        if (embarrilado.getObservacion() != null) {
            base = base + " | " + embarrilado.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String construirDescripcionEmbarriladoBarril(Embarrilado embarrilado, CervezaResponse cerveza) {
        String base = "Embarrilado #" + embarrilado.getId()
                + " - " + cerveza.nombre()
                + " (" + embarrilado.getCantidadBarriles()
                + " barriles de " + embarrilado.getCapacidadLitros().getLitros() + " L)";
        if (embarrilado.getObservacion() != null) {
            base = base + " | " + embarrilado.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String construirDescripcionAnulacionBarril(Embarrilado embarrilado) {
        return truncarDescripcion("Anulación embarrilado #" + embarrilado.getId()
                + ": " + embarrilado.getMotivoAnulacion());
    }

    private static String construirDescripcionAnulacionCerveza(Embarrilado embarrilado, CervezaResponse cerveza) {
        return truncarDescripcion("Anulación embarrilado #" + embarrilado.getId()
                + " - " + cerveza.nombre()
                + " (" + embarrilado.getLitrosTotales() + " L): "
                + embarrilado.getMotivoAnulacion());
    }

    private static String truncarDescripcion(String texto) {
        if (texto.length() <= MAX_DESCRIPCION_KARDEX) {
            return texto;
        }
        return texto.substring(0, MAX_DESCRIPCION_KARDEX);
    }
}
