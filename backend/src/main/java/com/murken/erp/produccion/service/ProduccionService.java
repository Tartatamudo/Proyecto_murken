package com.murken.erp.produccion.service;

import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.CurrentActorProvider;
import com.murken.erp.produccion.domain.CervezaInactivaProduccionException;
import com.murken.erp.produccion.domain.InsumosInsuficientesException;
import com.murken.erp.produccion.domain.Produccion;
import com.murken.erp.produccion.domain.ProduccionInsumo;
import com.murken.erp.produccion.domain.ProduccionNotFoundException;
import com.murken.erp.produccion.domain.RecetaInactivaProduccionException;
import com.murken.erp.produccion.dto.FaltanteInsumoDto;
import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.dto.PrevisualizacionInsumoDto;
import com.murken.erp.produccion.dto.PrevisualizacionProduccionResponse;
import com.murken.erp.produccion.dto.ProduccionResponse;
import com.murken.erp.produccion.repository.ProduccionRepository;
import com.murken.erp.recetas.dto.RecetaInsumoProduccionDto;
import com.murken.erp.recetas.dto.RecetaProduccionDto;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProduccionService {

    private static final Logger log = LoggerFactory.getLogger(ProduccionService.class);
    private static final int MAX_DESCRIPCION_KARDEX = 255;
    private static final BigDecimal CERO_ESCALADO = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

    private final ProduccionRepository produccionRepository;
    private final RecetaService recetaService;
    private final InsumoService insumoService;
    private final CervezaService cervezaService;
    private final KardexService kardexService;
    private final CurrentActorProvider currentActorProvider;

    public ProduccionService(
            ProduccionRepository produccionRepository,
            RecetaService recetaService,
            InsumoService insumoService,
            CervezaService cervezaService,
            KardexService kardexService,
            CurrentActorProvider currentActorProvider
    ) {
        this.produccionRepository = produccionRepository;
        this.recetaService = recetaService;
        this.insumoService = insumoService;
        this.cervezaService = cervezaService;
        this.kardexService = kardexService;
        this.currentActorProvider = currentActorProvider;
    }

    public List<ProduccionResponse> listar(
            Long recetaId,
            Long cervezaId,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Produccion> spec = construirSpecification(recetaId, cervezaId, desde, hasta);
        Sort orden = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));
        List<Produccion> producciones = produccionRepository.findAll(spec, orden);
        return enriquecerProducciones(producciones);
    }

    public Page<ProduccionResponse> listar(
            Long recetaId,
            Long cervezaId,
            OffsetDateTime desde,
            OffsetDateTime hasta,
            Pageable pageable
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        Specification<Produccion> spec = construirSpecification(recetaId, cervezaId, desde, hasta);
        // Paginamos primero sin JOIN FETCH para evitar HHH90003004 (paginación en memoria sobre colección).
        Page<Produccion> pagina = produccionRepository.findAll(spec, pageable);
        if (pagina.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Long> idsOrdenados = pagina.getContent().stream()
                .map(Produccion::getId)
                .toList();
        Map<Long, Produccion> conInsumosPorId = produccionRepository.findWithInsumosByIdIn(idsOrdenados).stream()
                .collect(Collectors.toMap(Produccion::getId, Function.identity()));
        List<Produccion> produccionesOrdenadas = idsOrdenados.stream()
                .map(conInsumosPorId::get)
                .filter(p -> p != null)
                .toList();

        return new PageImpl<>(enriquecerProducciones(produccionesOrdenadas), pageable, pagina.getTotalElements());
    }

    private Specification<Produccion> construirSpecification(
            Long recetaId,
            Long cervezaId,
            OffsetDateTime desde,
            OffsetDateTime hasta
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (recetaId != null) {
                predicates.add(cb.equal(root.get("recetaId"), recetaId));
            }
            if (cervezaId != null) {
                predicates.add(cb.equal(root.get("cervezaId"), cervezaId));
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

    private List<ProduccionResponse> enriquecerProducciones(List<Produccion> producciones) {
        if (producciones.isEmpty()) {
            return List.of();
        }

        Set<Long> recetaIds = new HashSet<>();
        Set<Long> cervezaIds = new HashSet<>();
        Set<Long> insumoIds = new HashSet<>();
        for (Produccion produccion : producciones) {
            recetaIds.add(produccion.getRecetaId());
            cervezaIds.add(produccion.getCervezaId());
            for (ProduccionInsumo item : produccion.getInsumos()) {
                insumoIds.add(item.getInsumoId());
            }
        }

        Map<Long, String> recetasPorId = recetaService.obtenerNombresPorIds(recetaIds);
        Map<Long, String> cervezasPorId = cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);

        return producciones.stream()
                .map(produccion -> ProduccionResponse.from(
                        produccion,
                        recetasPorId.get(produccion.getRecetaId()),
                        cervezasPorId.get(produccion.getCervezaId()),
                        null,
                        insumosPorId
                ))
                .toList();
    }

    public ProduccionResponse obtenerPorId(Long id) {
        Produccion produccion = produccionRepository.findWithInsumosById(id)
                .orElseThrow(() -> new ProduccionNotFoundException(id));
        RecetaResponse receta = recetaService.obtenerPorId(produccion.getRecetaId());
        CervezaResponse cerveza = cervezaService.obtenerPorId(produccion.getCervezaId());
        Map<Long, InsumoResponse> insumosPorId = cargarInsumosPorId(produccion);
        return ProduccionResponse.from(
                produccion,
                receta.nombre(),
                cerveza.nombre(),
                null,
                insumosPorId
        );
    }

    public PrevisualizacionProduccionResponse previsualizar(Long recetaId) {
        RecetaProduccionDto receta = recetaService.obtenerRecetaParaProduccion(recetaId);
        CervezaResponse cerveza = cervezaService.obtenerPorId(receta.cervezaId());
        List<RecetaInsumoProduccionDto> ingredientesOrdenados = ordenarIngredientes(receta.insumos());

        List<PrevisualizacionInsumoDto> insumosPrev = new ArrayList<>(ingredientesOrdenados.size());
        List<FaltanteInsumoDto> faltantes = new ArrayList<>();
        boolean todosInsumosActivos = true;

        Set<Long> insumoIds = ingredientesOrdenados.stream()
                .map(RecetaInsumoProduccionDto::insumoId)
                .collect(Collectors.toSet());
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);

        for (RecetaInsumoProduccionDto ing : ingredientesOrdenados) {
            InsumoResponse insumo = insumosPorId.get(ing.insumoId());
            if (insumo == null) {
                throw new InsumoNotFoundException(ing.insumoId());
            }
            if (!insumo.activo()) {
                todosInsumosActivos = false;
            }
            BigDecimal requerido = ing.cantidad().setScale(3, RoundingMode.HALF_UP);
            BigDecimal disponible = insumo.stockActual().setScale(3, RoundingMode.HALF_UP);
            BigDecimal diferencia = requerido.subtract(disponible).setScale(3, RoundingMode.HALF_UP);
            boolean suficiente = diferencia.compareTo(BigDecimal.ZERO) <= 0;
            BigDecimal faltante = suficiente ? CERO_ESCALADO : diferencia;
            String unidad = insumo.unidadMedida().getCodigo();

            insumosPrev.add(new PrevisualizacionInsumoDto(
                    insumo.id(),
                    insumo.nombre(),
                    unidad,
                    requerido,
                    disponible,
                    faltante,
                    suficiente
            ));
            if (!suficiente) {
                faltantes.add(new FaltanteInsumoDto(
                        insumo.id(),
                        insumo.nombre(),
                        unidad,
                        requerido,
                        disponible,
                        faltante
                ));
            }
        }

        boolean puedePreparar = receta.activa()
                && cerveza.activo()
                && todosInsumosActivos
                && faltantes.isEmpty();
        return new PrevisualizacionProduccionResponse(
                receta.recetaId(),
                receta.recetaNombre(),
                receta.activa(),
                receta.cervezaId(),
                receta.cervezaNombre(),
                receta.litrosRendimiento().setScale(3, RoundingMode.HALF_UP),
                puedePreparar,
                insumosPrev,
                faltantes
        );
    }

    @Transactional
    public ProduccionResponse preparar(PrepararProduccionRequest request) {
        if (request == null || request.recetaId() == null) {
            throw new IllegalArgumentException("La receta es obligatoria");
        }

        RecetaProduccionDto receta = recetaService.obtenerRecetaParaProduccionBloqueada(request.recetaId());
        if (!receta.activa()) {
            throw new RecetaInactivaProduccionException(receta.recetaId(), receta.recetaNombre());
        }

        CervezaResponse cerveza = cervezaService.obtenerBloqueada(receta.cervezaId());
        if (!cerveza.activo()) {
            throw new CervezaInactivaProduccionException(cerveza.id(), cerveza.nombre());
        }

        List<RecetaInsumoProduccionDto> ingredientesOrdenados = ordenarIngredientes(receta.insumos());
        if (ingredientesOrdenados.isEmpty()) {
            throw new IllegalArgumentException("La receta no tiene insumos configurados");
        }

        // Bloquear en orden ascendente de insumoId y validar en bloque sin mutar ningún saldo
        Map<Long, BigDecimal> cantidadesRequeridas = new LinkedHashMap<>();
        List<FaltanteInsumoDto> faltantes = new ArrayList<>();

        for (RecetaInsumoProduccionDto ing : ingredientesOrdenados) {
            InsumoResponse insumo = insumoService.obtenerBloqueado(ing.insumoId());
            if (!insumo.activo()) {
                throw new IllegalArgumentException(
                        "El insumo '" + insumo.nombre() + "' se encuentra inactivo y no puede usarse en producción"
                );
            }
            BigDecimal requerido = ing.cantidad().setScale(3, RoundingMode.HALF_UP);
            BigDecimal disponible = insumo.stockActual().setScale(3, RoundingMode.HALF_UP);
            cantidadesRequeridas.put(insumo.id(), requerido);

            if (disponible.compareTo(requerido) < 0) {
                BigDecimal faltante = requerido.subtract(disponible).setScale(3, RoundingMode.HALF_UP);
                faltantes.add(new FaltanteInsumoDto(
                        insumo.id(),
                        insumo.nombre(),
                        insumo.unidadMedida().getCodigo(),
                        requerido,
                        disponible,
                        faltante
                ));
            }
        }

        if (!faltantes.isEmpty()) {
            log.warn(
                    "evento=produccion_rechazada_faltantes recetaId={} cervezaId={} cantidadFaltantes={}",
                    receta.recetaId(),
                    cerveza.id(),
                    faltantes.size()
            );
            throw new InsumosInsuficientesException(receta.recetaId(), receta.recetaNombre(), faltantes);
        }

        // Mutación atómica dentro de la misma transacción
        Produccion nuevaProduccion = new Produccion(
                receta.recetaId(),
                cerveza.id(),
                receta.litrosRendimiento(),
                request.observacion(),
                cantidadesRequeridas
        );
        nuevaProduccion.setCreatedBy(currentActorProvider.currentActor());
        Produccion guardada = produccionRepository.saveAndFlush(nuevaProduccion);

        Map<Long, InsumoResponse> insumosActualizadosPorId = new LinkedHashMap<>();
        for (RecetaInsumoProduccionDto ing : ingredientesOrdenados) {
            Long insumoId = ing.insumoId();
            BigDecimal requerido = cantidadesRequeridas.get(insumoId);
            InsumoResponse insumoActualizado = insumoService.descontarStock(insumoId, requerido);
            insumosActualizadosPorId.put(insumoId, insumoActualizado);

            kardexService.registrarSalidaInsumo(
                    insumoId,
                    OrigenMovimientoKardex.PRODUCCION,
                    guardada.getId(),
                    requerido,
                    insumoActualizado.stockActual(),
                    construirDescripcionSalidaInsumo(guardada, receta, insumoActualizado, requerido)
            );
        }

        CervezaResponse cervezaActualizada = cervezaService.aumentarStockLitros(
                cerveza.id(),
                guardada.getLitrosProducidos()
        );
        kardexService.registrarEntradaCerveza(
                cerveza.id(),
                OrigenMovimientoKardex.PRODUCCION,
                guardada.getId(),
                guardada.getLitrosProducidos(),
                cervezaActualizada.stockLitros(),
                construirDescripcionEntradaCerveza(guardada, receta, cervezaActualizada)
        );
        log.info(
                "evento=produccion_completada produccionId={} recetaId={} cervezaId={} litrosProducidos={} actor={}",
                guardada.getId(),
                receta.recetaId(),
                cerveza.id(),
                guardada.getLitrosProducidos(),
                guardada.getCreatedBy()
        );

        return ProduccionResponse.from(
                guardada,
                receta.recetaNombre(),
                cervezaActualizada.nombre(),
                cervezaActualizada.stockLitros(),
                insumosActualizadosPorId
        );
    }

    private Map<Long, InsumoResponse> cargarInsumosPorId(Produccion produccion) {
        Set<Long> insumoIds = produccion.getInsumos().stream()
                .map(ProduccionInsumo::getInsumoId)
                .collect(Collectors.toSet());
        return new HashMap<>(insumoService.obtenerPorIds(insumoIds));
    }

    private static List<RecetaInsumoProduccionDto> ordenarIngredientes(List<RecetaInsumoProduccionDto> ingredientes) {
        if (ingredientes == null || ingredientes.isEmpty()) {
            return List.of();
        }
        return ingredientes.stream()
                .sorted(Comparator.comparing(RecetaInsumoProduccionDto::insumoId))
                .toList();
    }

    private static String construirDescripcionSalidaInsumo(
            Produccion produccion,
            RecetaProduccionDto receta,
            InsumoResponse insumo,
            BigDecimal cantidad
    ) {
        String base = "Producción #" + produccion.getId()
                + " (" + receta.recetaNombre() + ") - consumo "
                + insumo.nombre() + " (" + cantidad + " " + insumo.unidadMedida().getCodigo() + ")";
        return truncarDescripcion(base);
    }

    private static String construirDescripcionEntradaCerveza(
            Produccion produccion,
            RecetaProduccionDto receta,
            CervezaResponse cerveza
    ) {
        String base = "Producción #" + produccion.getId()
                + " (" + receta.recetaNombre() + ") - "
                + cerveza.nombre() + " (" + produccion.getLitrosProducidos() + " L)";
        if (produccion.getObservacion() != null) {
            base = base + " | " + produccion.getObservacion();
        }
        return truncarDescripcion(base);
    }

    private static String truncarDescripcion(String texto) {
        if (texto.length() <= MAX_DESCRIPCION_KARDEX) {
            return texto;
        }
        return texto.substring(0, MAX_DESCRIPCION_KARDEX);
    }
}
