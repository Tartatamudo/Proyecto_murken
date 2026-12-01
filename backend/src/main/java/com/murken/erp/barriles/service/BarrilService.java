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
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BarrilService {

    private static final int MAX_DESCRIPCION_KARDEX = 255;

    private final BarrilStockRepository barrilStockRepository;
    private final EmbarriladoRepository embarriladoRepository;
    private final CervezaService cervezaService;
    private final KardexService kardexService;

    public BarrilService(
            BarrilStockRepository barrilStockRepository,
            EmbarriladoRepository embarriladoRepository,
            CervezaService cervezaService,
            KardexService kardexService
    ) {
        this.barrilStockRepository = barrilStockRepository;
        this.embarriladoRepository = embarriladoRepository;
        this.cervezaService = cervezaService;
        this.kardexService = kardexService;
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

        Map<Long, String> cervezasPorId = cargarNombresCerveza();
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

        Specification<Embarrilado> spec = (root, query, cb) -> {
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

        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Embarrilado> embarrilados = embarriladoRepository.findAll(spec, orden);
        if (embarrilados.isEmpty()) {
            return List.of();
        }

        Map<Long, String> cervezasPorId = cargarNombresCerveza();
        return embarrilados.stream()
                .map(item -> EmbarriladoResponse.from(item, cervezasPorId.get(item.getCervezaId()), null, null))
                .toList();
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

    @Transactional
    public BarrilStockResponse devolverBarrilesLlenos(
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
            throw new IllegalArgumentException("La cantidad de barriles a devolver debe ser mayor a 0");
        }

        BarrilStock barrilStock = barrilStockRepository
                .findByCervezaIdAndCapacidadLitrosForUpdate(cervezaId, capacidadLitros)
                .orElseThrow(() -> new BarrilStockNotFoundException(cervezaId, capacidadLitros));

        barrilStock.sumarLlenos(cantidadBarriles);
        BarrilStock guardado = barrilStockRepository.saveAndFlush(barrilStock);
        CervezaResponse cerveza = cervezaService.obtenerPorId(cervezaId);
        return BarrilStockResponse.from(guardado, cerveza.nombre());
    }

    private Map<Long, String> cargarNombresCerveza() {
        return cervezaService.listar(null, null).stream()
                .collect(Collectors.toMap(CervezaResponse::id, CervezaResponse::nombre));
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
