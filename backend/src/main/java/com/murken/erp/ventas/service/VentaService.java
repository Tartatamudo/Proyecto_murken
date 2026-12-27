package com.murken.erp.ventas.service;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.CurrentActorProvider;
import com.murken.erp.ventas.domain.CervezaInactivaVentaException;
import com.murken.erp.ventas.domain.EstadoVenta;
import com.murken.erp.ventas.domain.PrecioTotalInconsistenteException;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.domain.Venta;
import com.murken.erp.ventas.domain.VentaNotFoundException;
import com.murken.erp.ventas.dto.AnularVentaRequest;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.dto.VentaResponse;
import com.murken.erp.ventas.repository.VentaRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
public class VentaService {

    private static final Logger log = LoggerFactory.getLogger(VentaService.class);
    private static final int MAX_DESCRIPCION_KARDEX = 255;
    private static final BigDecimal TOLERANCIA_TOTAL = new BigDecimal("0.01");

    private final VentaRepository ventaRepository;
    private final CervezaService cervezaService;
    private final BarrilService barrilService;
    private final KardexService kardexService;
    private final CurrentActorProvider currentActorProvider;

    public VentaService(
            VentaRepository ventaRepository,
            CervezaService cervezaService,
            BarrilService barrilService,
            KardexService kardexService,
            CurrentActorProvider currentActorProvider
    ) {
        this.ventaRepository = ventaRepository;
        this.cervezaService = cervezaService;
        this.barrilService = barrilService;
        this.kardexService = kardexService;
        this.currentActorProvider = currentActorProvider;
    }

    public List<VentaResponse> listar(
            Long cervezaId,
            TipoVenta tipoVenta,
            EstadoVenta estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Venta> spec = construirSpecification(cervezaId, tipoVenta, estado, desde, hasta);
        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Venta> ventas = ventaRepository.findAll(spec, orden);
        if (ventas.isEmpty()) {
            return List.of();
        }

        Set<Long> cervezaIds = ventas.stream()
                .map(Venta::getCervezaId)
                .collect(Collectors.toSet());
        Map<Long, String> cervezasPorId = cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));

        return ventas.stream()
                .map(venta -> VentaResponse.from(venta, cervezasPorId.get(venta.getCervezaId()), null, null))
                .toList();
    }

    public Page<VentaResponse> listar(
            Long cervezaId,
            TipoVenta tipoVenta,
            EstadoVenta estado,
            OffsetDateTime desde,
            OffsetDateTime hasta,
            Pageable pageable
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Venta> spec = construirSpecification(cervezaId, tipoVenta, estado, desde, hasta);
        Page<Venta> pagina = ventaRepository.findAll(spec, pageable);
        if (pagina.isEmpty()) {
            return pagina.map(venta -> VentaResponse.from(venta, null, null, null));
        }
        Set<Long> cervezaIds = pagina.getContent().stream()
                .map(Venta::getCervezaId)
                .collect(Collectors.toSet());
        Map<Long, String> cervezasPorId = cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));
        return pagina.map(venta -> VentaResponse.from(venta, cervezasPorId.get(venta.getCervezaId()), null, null));
    }

    private Specification<Venta> construirSpecification(
            Long cervezaId,
            TipoVenta tipoVenta,
            EstadoVenta estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cervezaId != null) {
                predicates.add(cb.equal(root.get("cervezaId"), cervezaId));
            }
            if (tipoVenta != null) {
                predicates.add(cb.equal(root.get("tipoVenta"), tipoVenta));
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

    public VentaResponse obtenerPorId(Long id) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new VentaNotFoundException(id));
        CervezaResponse cerveza = cervezaService.obtenerPorId(venta.getCervezaId());
        return VentaResponse.from(venta, cerveza.nombre(), null, null);
    }

    @Transactional
    public VentaResponse registrar(VentaRequest request) {
        Objects.requireNonNull(request, "La solicitud de venta es obligatoria");
        validarRequestBasico(request);

        CervezaResponse cerveza = cervezaService.obtenerBloqueada(request.cervezaId());
        if (!cerveza.activo()) {
            throw new CervezaInactivaVentaException(cerveza.id(), cerveza.nombre());
        }

        if (request.tipoVenta() == TipoVenta.GRANEL) {
            return registrarVentaGranel(request, cerveza);
        }
        return registrarVentaBarril(request, cerveza);
    }

    @Transactional
    public VentaResponse anular(Long id, AnularVentaRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("El identificador de la venta es obligatorio");
        }
        Objects.requireNonNull(request, "La solicitud de anulación es obligatoria");

        Venta venta = ventaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new VentaNotFoundException(id));

        venta.anular(request.motivo(), OffsetDateTime.now(ZoneOffset.UTC));
        venta.setAnuladoPor(currentActorProvider.currentActor());
        Venta anulada = ventaRepository.saveAndFlush(venta);

        if (anulada.getTipoVenta() == TipoVenta.GRANEL) {
            CervezaResponse actualizada = cervezaService.aumentarStockLitros(
                    anulada.getCervezaId(),
                    anulada.getLitros()
            );
            kardexService.registrarEntradaCerveza(
                    anulada.getCervezaId(),
                    OrigenMovimientoKardex.ANULACION_VENTA,
                    anulada.getId(),
                    anulada.getLitros(),
                    actualizada.stockLitros(),
                    construirDescripcionAnulacion(anulada)
            );
            log.info(
                    "evento=venta_anulada ventaId={} tipoVenta={} cervezaId={} actor={}",
                    anulada.getId(),
                    anulada.getTipoVenta(),
                    anulada.getCervezaId(),
                    anulada.getAnuladoPor()
            );
            return VentaResponse.from(anulada, actualizada.nombre(), actualizada.stockLitros(), null);
        }

        BarrilStockResponse barrilActualizado = barrilService.devolverBarrilesLlenos(
                anulada.getBarrilStockId(),
                anulada.getCantidadBarriles()
        );
        kardexService.registrarEntradaBarril(
                anulada.getBarrilStockId(),
                OrigenMovimientoKardex.ANULACION_VENTA,
                anulada.getId(),
                BigDecimal.valueOf(anulada.getCantidadBarriles()),
                BigDecimal.valueOf(barrilActualizado.cantidadLlenos()),
                construirDescripcionAnulacion(anulada)
        );
        log.info(
                "evento=venta_anulada ventaId={} tipoVenta={} cervezaId={} actor={}",
                anulada.getId(),
                anulada.getTipoVenta(),
                anulada.getCervezaId(),
                anulada.getAnuladoPor()
        );
        return VentaResponse.from(anulada, barrilActualizado.cervezaNombre(), null, barrilActualizado.cantidadLlenos());
    }

    private VentaResponse registrarVentaGranel(VentaRequest request, CervezaResponse cerveza) {
        BigDecimal litros = request.litros().setScale(3, RoundingMode.HALF_UP);
        CervezaResponse actualizada = cervezaService.descontarStockLitros(cerveza.id(), litros);

        Venta nuevaVenta = Venta.granel(
                cerveza.id(),
                litros,
                request.precioUnitario(),
                request.precioTotal(),
                request.observacion()
        );
        nuevaVenta.setCreatedBy(currentActorProvider.currentActor());
        Venta guardada = ventaRepository.saveAndFlush(nuevaVenta);

        kardexService.registrarSalidaCerveza(
                cerveza.id(),
                OrigenMovimientoKardex.VENTA,
                guardada.getId(),
                guardada.getLitros(),
                actualizada.stockLitros(),
                construirDescripcionVentaGranel(guardada, actualizada)
        );
        log.info(
                "evento=venta_registrada ventaId={} tipoVenta={} cervezaId={} litros={} cantidadBarriles={} precioTotal={} actor={}",
                guardada.getId(),
                guardada.getTipoVenta(),
                guardada.getCervezaId(),
                guardada.getLitros(),
                guardada.getCantidadBarriles(),
                guardada.getPrecioTotal(),
                guardada.getCreatedBy()
        );

        return VentaResponse.from(guardada, actualizada.nombre(), actualizada.stockLitros(), null);
    }

    private VentaResponse registrarVentaBarril(VentaRequest request, CervezaResponse cerveza) {
        CapacidadBarril capacidad = CapacidadBarril.fromLitros(request.capacidadBarrilLitros());
        int cantidadBarriles = request.cantidadBarriles();

        BarrilStockResponse barrilActualizado = barrilService.descontarBarrilesLlenos(
                cerveza.id(),
                capacidad,
                cantidadBarriles
        );

        BigDecimal litros = BigDecimal.valueOf((long) capacidad.getLitros() * cantidadBarriles)
                .setScale(3, RoundingMode.HALF_UP);

        Venta nuevaVenta = Venta.barril(
                cerveza.id(),
                barrilActualizado.id(),
                capacidad,
                cantidadBarriles,
                litros,
                request.precioUnitario(),
                request.precioTotal(),
                request.observacion()
        );
        nuevaVenta.setCreatedBy(currentActorProvider.currentActor());
        Venta guardada = ventaRepository.saveAndFlush(nuevaVenta);

        kardexService.registrarSalidaBarril(
                barrilActualizado.id(),
                OrigenMovimientoKardex.VENTA,
                guardada.getId(),
                BigDecimal.valueOf(cantidadBarriles),
                BigDecimal.valueOf(barrilActualizado.cantidadLlenos()),
                construirDescripcionVentaBarril(guardada, cerveza)
        );
        log.info(
                "evento=venta_registrada ventaId={} tipoVenta={} cervezaId={} litros={} cantidadBarriles={} precioTotal={} actor={}",
                guardada.getId(),
                guardada.getTipoVenta(),
                guardada.getCervezaId(),
                guardada.getLitros(),
                guardada.getCantidadBarriles(),
                guardada.getPrecioTotal(),
                guardada.getCreatedBy()
        );

        return VentaResponse.from(guardada, cerveza.nombre(), null, barrilActualizado.cantidadLlenos());
    }

    private static void validarRequestBasico(VentaRequest request) {
        if (request.cervezaId() == null) {
            throw new IllegalArgumentException("La cerveza es obligatoria");
        }
        if (request.tipoVenta() == null) {
            throw new IllegalArgumentException("El tipo de venta es obligatorio");
        }
        if (request.precioUnitario() == null || request.precioUnitario().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio unitario no puede ser negativo");
        }
        if (request.precioTotal() == null || request.precioTotal().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio total no puede ser negativo");
        }

        if (request.tipoVenta() == TipoVenta.GRANEL) {
            if (request.capacidadBarrilLitros() != null || request.cantidadBarriles() != null) {
                throw new IllegalArgumentException(
                        "En modalidad GRANEL no se deben indicar capacidad ni cantidad de barriles"
                );
            }
            if (request.litros() == null
                    || request.litros().compareTo(BigDecimal.ZERO) <= 0
                    || request.litros().setScale(3, RoundingMode.HALF_UP).compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Los litros de venta son obligatorios y deben ser mayores a 0");
            }
            BigDecimal esperado = request.litros().setScale(3, RoundingMode.HALF_UP)
                    .multiply(request.precioUnitario().setScale(2, RoundingMode.HALF_UP))
                    .setScale(2, RoundingMode.HALF_UP);
            validarPrecioTotal(esperado, request.precioTotal());
            return;
        }

        if (request.litros() != null) {
            throw new IllegalArgumentException("En modalidad BARRIL no se debe indicar litros");
        }
        if (request.capacidadBarrilLitros() == null) {
            throw new IllegalArgumentException("La capacidad de barril es obligatoria para ventas en modalidad BARRIL");
        }
        CapacidadBarril.fromLitros(request.capacidadBarrilLitros());
        if (request.cantidadBarriles() == null || request.cantidadBarriles() < 1) {
            throw new IllegalArgumentException("La cantidad de barriles debe ser mayor o igual a 1");
        }
        if (request.cantidadBarriles() > 10000) {
            throw new IllegalArgumentException("La cantidad de barriles no puede superar 10000");
        }
        BigDecimal esperado = BigDecimal.valueOf(request.cantidadBarriles())
                .multiply(request.precioUnitario().setScale(2, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
        validarPrecioTotal(esperado, request.precioTotal());
    }

    private static void validarPrecioTotal(BigDecimal esperado, BigDecimal precioTotal) {
        BigDecimal enviado = precioTotal.setScale(2, RoundingMode.HALF_UP);
        if (enviado.subtract(esperado).abs().compareTo(TOLERANCIA_TOTAL) > 0) {
            throw new PrecioTotalInconsistenteException(esperado, enviado);
        }
    }

    private static String construirDescripcionVentaGranel(Venta venta, CervezaResponse cerveza) {
        String base = "Venta #" + venta.getId() + " - " + cerveza.nombre()
                + " (" + venta.getLitros() + " L a granel)";
        if (venta.getObservacion() != null) {
            base = base + " | " + venta.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String construirDescripcionVentaBarril(Venta venta, CervezaResponse cerveza) {
        String base = "Venta #" + venta.getId() + " - " + cerveza.nombre()
                + " (" + venta.getCantidadBarriles() + " barriles de "
                + venta.getCapacidadBarrilLitros() + " L)";
        if (venta.getObservacion() != null) {
            base = base + " | " + venta.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String construirDescripcionAnulacion(Venta venta) {
        return truncarDescripcion("Anulación venta #" + venta.getId() + ": " + venta.getMotivoAnulacion());
    }

    private static String truncarDescripcion(String texto) {
        if (texto.length() <= MAX_DESCRIPCION_KARDEX) {
            return texto;
        }
        return texto.substring(0, MAX_DESCRIPCION_KARDEX);
    }
}
