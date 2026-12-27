package com.murken.erp.compras.service;

import com.murken.erp.compras.domain.Compra;
import com.murken.erp.compras.domain.CompraNotFoundException;
import com.murken.erp.compras.domain.CompraYaAnuladaException;
import com.murken.erp.compras.domain.CostoTotalInconsistenteException;
import com.murken.erp.compras.domain.EstadoCompra;
import com.murken.erp.compras.domain.InsumoInactivoCompraException;
import com.murken.erp.compras.dto.AnularCompraRequest;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.dto.CompraResponse;
import com.murken.erp.compras.repository.CompraRepository;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.CurrentActorProvider;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
public class CompraService {

    private static final Logger log = LoggerFactory.getLogger(CompraService.class);
    private static final int MAX_DESCRIPCION_KARDEX = 255;
    private static final BigDecimal TOLERANCIA_TOTAL = new BigDecimal("0.01");

    private final CompraRepository compraRepository;
    private final InsumoService insumoService;
    private final KardexService kardexService;
    private final CurrentActorProvider currentActorProvider;

    public CompraService(
            CompraRepository compraRepository,
            InsumoService insumoService,
            KardexService kardexService,
            CurrentActorProvider currentActorProvider
    ) {
        this.compraRepository = compraRepository;
        this.insumoService = insumoService;
        this.kardexService = kardexService;
        this.currentActorProvider = currentActorProvider;
    }

    public List<CompraResponse> listar(
            Long insumoId,
            EstadoCompra estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Compra> spec = construirSpecification(insumoId, estado, desde, hasta);
        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Compra> compras = compraRepository.findAll(spec, orden);
        return enriquecerCompras(compras);
    }

    public Page<CompraResponse> listar(
            Long insumoId,
            EstadoCompra estado,
            OffsetDateTime desde,
            OffsetDateTime hasta,
            Pageable pageable
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Compra> spec = construirSpecification(insumoId, estado, desde, hasta);
        Page<Compra> pagina = compraRepository.findAll(spec, pageable);
        if (pagina.isEmpty()) {
            return pagina.map(c -> CompraResponse.from(c, null, null, null));
        }
        Set<Long> insumoIds = pagina.getContent().stream()
                .map(Compra::getInsumoId)
                .collect(Collectors.toSet());
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);
        return pagina.map(compra -> toResponse(compra, insumosPorId.get(compra.getInsumoId())));
    }

    private Specification<Compra> construirSpecification(
            Long insumoId,
            EstadoCompra estado,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (insumoId != null) {
                predicates.add(cb.equal(root.get("insumoId"), insumoId));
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

    private List<CompraResponse> enriquecerCompras(List<Compra> compras) {
        if (compras.isEmpty()) {
            return List.of();
        }
        Set<Long> insumoIds = compras.stream()
                .map(Compra::getInsumoId)
                .collect(Collectors.toSet());
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);
        return compras.stream()
                .map(compra -> toResponse(compra, insumosPorId.get(compra.getInsumoId())))
                .toList();
    }

    private static CompraResponse toResponse(Compra compra, InsumoResponse insumo) {
        String insumoNombre = insumo != null ? insumo.nombre() : null;
        String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
        return CompraResponse.from(compra, insumoNombre, unidadMedida, null);
    }

    public CompraResponse obtenerPorId(Long id) {
        Compra compra = compraRepository.findById(id)
                .orElseThrow(() -> new CompraNotFoundException(id));
        InsumoResponse insumo = insumoService.obtenerPorId(compra.getInsumoId());
        return CompraResponse.from(
                compra,
                insumo.nombre(),
                insumo.unidadMedida().getCodigo(),
                null
        );
    }

    @Transactional
    public CompraResponse registrar(CompraRequest request) {
        validarCostoTotal(request);

        InsumoResponse insumo = insumoService.obtenerBloqueado(request.insumoId());
        if (!insumo.activo()) {
            throw new InsumoInactivoCompraException(insumo.id(), insumo.nombre());
        }

        InsumoResponse actualizado = insumoService.aumentarStock(insumo.id(), request.cantidad());

        Compra nuevaCompra = new Compra(
                insumo.id(),
                request.cantidad(),
                request.costoUnitario(),
                request.costoTotal(),
                request.observacion()
        );
        nuevaCompra.setCreatedBy(currentActorProvider.currentActor());
        Compra guardada = compraRepository.saveAndFlush(nuevaCompra);

        String descripcion = construirDescripcionCompra(guardada, actualizado);
        kardexService.registrarEntradaInsumo(
                insumo.id(),
                OrigenMovimientoKardex.COMPRA,
                guardada.getId(),
                guardada.getCantidad(),
                actualizado.stockActual(),
                descripcion
        );
        log.info(
                "evento=compra_registrada compraId={} insumoId={} cantidad={} costoTotal={} actor={}",
                guardada.getId(),
                insumo.id(),
                guardada.getCantidad(),
                guardada.getCostoTotal(),
                guardada.getCreatedBy()
        );

        return CompraResponse.from(
                guardada,
                actualizado.nombre(),
                actualizado.unidadMedida().getCodigo(),
                actualizado.stockActual()
        );
    }

    @Transactional
    public CompraResponse anular(Long id, AnularCompraRequest request) {
        Compra compra = compraRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CompraNotFoundException(id));

        if (compra.getEstado() == EstadoCompra.ANULADA) {
            throw new CompraYaAnuladaException(id);
        }

        InsumoResponse actualizado = insumoService.descontarStock(compra.getInsumoId(), compra.getCantidad());

        compra.anular(request.motivo().trim(), OffsetDateTime.now(ZoneOffset.UTC));
        compra.setAnuladoPor(currentActorProvider.currentActor());
        Compra anulada = compraRepository.saveAndFlush(compra);

        String descripcion = construirDescripcionAnulacion(anulada);
        kardexService.registrarSalidaInsumo(
                anulada.getInsumoId(),
                OrigenMovimientoKardex.ANULACION_COMPRA,
                anulada.getId(),
                anulada.getCantidad(),
                actualizado.stockActual(),
                descripcion
        );
        log.info(
                "evento=compra_anulada compraId={} insumoId={} cantidad={} actor={}",
                anulada.getId(),
                anulada.getInsumoId(),
                anulada.getCantidad(),
                anulada.getAnuladoPor()
        );

        return CompraResponse.from(
                anulada,
                actualizado.nombre(),
                actualizado.unidadMedida().getCodigo(),
                actualizado.stockActual()
        );
    }

    private static void validarCostoTotal(CompraRequest request) {
        if (request == null || request.cantidad() == null || request.costoUnitario() == null || request.costoTotal() == null) {
            throw new IllegalArgumentException("La cantidad, el costo unitario y el costo total son obligatorios");
        }
        BigDecimal esperado = request.cantidad().setScale(3, RoundingMode.HALF_UP)
                .multiply(request.costoUnitario().setScale(2, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal enviado = request.costoTotal().setScale(2, RoundingMode.HALF_UP);
        if (enviado.subtract(esperado).abs().compareTo(TOLERANCIA_TOTAL) > 0) {
            throw new CostoTotalInconsistenteException(esperado, enviado);
        }
    }

    private static String construirDescripcionCompra(Compra compra, InsumoResponse insumo) {
        String base = "Compra #" + compra.getId() + " - " + insumo.nombre()
                + " (" + compra.getCantidad() + " " + insumo.unidadMedida().getCodigo() + ")";
        if (compra.getObservacion() != null) {
            base = base + " | " + compra.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String construirDescripcionAnulacion(Compra compra) {
        return truncarDescripcion("Anulación compra #" + compra.getId() + ": " + compra.getMotivoAnulacion());
    }

    private static String truncarDescripcion(String texto) {
        if (texto.length() <= MAX_DESCRIPCION_KARDEX) {
            return texto;
        }
        return texto.substring(0, MAX_DESCRIPCION_KARDEX);
    }
}
