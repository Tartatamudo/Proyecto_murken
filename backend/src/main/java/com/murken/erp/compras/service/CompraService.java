package com.murken.erp.compras.service;

import com.murken.erp.alertas.service.AlertaService;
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
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompraService {

    private static final int MAX_DESCRIPCION_KARDEX = 255;
    private static final BigDecimal TOLERANCIA_TOTAL = new BigDecimal("0.01");

    private final CompraRepository compraRepository;
    private final InsumoService insumoService;
    private final KardexService kardexService;
    private final AlertaService alertaService;

    public CompraService(
            CompraRepository compraRepository,
            InsumoService insumoService,
            KardexService kardexService,
            AlertaService alertaService
    ) {
        this.compraRepository = compraRepository;
        this.insumoService = insumoService;
        this.kardexService = kardexService;
        this.alertaService = alertaService;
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

        Specification<Compra> spec = (root, query, cb) -> {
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

        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Compra> compras = compraRepository.findAll(spec, orden);
        if (compras.isEmpty()) {
            return List.of();
        }

        Map<Long, InsumoResponse> insumosPorId = insumoService.listar(null, null).stream()
                .collect(Collectors.toMap(InsumoResponse::id, Function.identity()));

        return compras.stream()
                .map(compra -> {
                    InsumoResponse insumo = insumosPorId.get(compra.getInsumoId());
                    String insumoNombre = insumo != null ? insumo.nombre() : null;
                    String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
                    return CompraResponse.from(compra, insumoNombre, unidadMedida, null);
                })
                .toList();
    }

    public Page<CompraResponse> listarPaginado(
            Long insumoId,
            EstadoCompra estado,
            OffsetDateTime desde,
            OffsetDateTime hasta,
            int page,
            int size
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        if (page < 0) {
            throw new IllegalArgumentException("El parámetro 'page' debe ser mayor o igual a 0");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("El parámetro 'size' debe estar entre 1 y 100");
        }

        Specification<Compra> spec = (root, query, cb) -> {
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

        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        Page<Compra> pagina = compraRepository.findAll(spec, PageRequest.of(page, size, orden));
        if (pagina.isEmpty()) {
            return pagina.map(c -> null);
        }

        Map<Long, InsumoResponse> insumosPorId = insumoService.listar(null, null).stream()
                .collect(Collectors.toMap(InsumoResponse::id, Function.identity()));

        return pagina.map(compra -> {
            InsumoResponse insumo = insumosPorId.get(compra.getInsumoId());
            String insumoNombre = insumo != null ? insumo.nombre() : null;
            String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
            return CompraResponse.from(compra, insumoNombre, unidadMedida, null);
        });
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

        InsumoResponse insumo = insumoService.obtenerPorId(request.insumoId());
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

        alertaService.evaluarInsumo(insumo.id());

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

        alertaService.evaluarInsumo(anulada.getInsumoId());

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
