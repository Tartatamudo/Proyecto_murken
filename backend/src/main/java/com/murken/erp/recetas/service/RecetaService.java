package com.murken.erp.recetas.service;

import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.recetas.domain.Receta;
import com.murken.erp.recetas.domain.RecetaDuplicadaException;
import com.murken.erp.recetas.domain.RecetaInsumo;
import com.murken.erp.recetas.domain.RecetaNotFoundException;
import com.murken.erp.recetas.dto.RecetaInsumoProduccionDto;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaProduccionDto;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.repository.RecetaRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecetaService {

    private final RecetaRepository recetaRepository;
    private final CervezaService cervezaService;
    private final InsumoService insumoService;

    public RecetaService(
            RecetaRepository recetaRepository,
            CervezaService cervezaService,
            InsumoService insumoService
    ) {
        this.recetaRepository = recetaRepository;
        this.cervezaService = cervezaService;
        this.insumoService = insumoService;
    }

    public List<RecetaResponse> listar(Boolean activa, Long cervezaId, String q) {
        String termino = (q == null || q.isBlank()) ? null : q.trim();
        List<Receta> recetas = buscarRecetasFiltradas(activa, cervezaId, termino);

        if (recetas.isEmpty()) {
            return List.of();
        }

        Set<Long> cervezaIds = new HashSet<>();
        Set<Long> insumoIds = new HashSet<>();
        for (Receta receta : recetas) {
            cervezaIds.add(receta.getCervezaId());
            for (RecetaInsumo item : receta.getInsumos()) {
                insumoIds.add(item.getInsumoId());
            }
        }

        Map<Long, String> cervezasPorId = cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));
        Map<Long, InsumoResponse> insumosPorId = insumoService.obtenerPorIds(insumoIds);

        return recetas.stream()
                .map(receta -> RecetaResponse.from(
                        receta,
                        cervezasPorId.get(receta.getCervezaId()),
                        insumosPorId
                ))
                .toList();
    }

    public Map<Long, String> obtenerNombresPorIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return recetaRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Receta::getId, Receta::getNombre));
    }

    private List<Receta> buscarRecetasFiltradas(Boolean activa, Long cervezaId, String termino) {
        if (termino == null) {
            if (activa == null && cervezaId == null) {
                return recetaRepository.findAllByOrderByNombreAsc();
            } else if (activa != null && cervezaId == null) {
                return recetaRepository.findByActivaOrderByNombreAsc(activa);
            } else if (activa == null) {
                return recetaRepository.findByCervezaIdOrderByNombreAsc(cervezaId);
            } else {
                return recetaRepository.findByActivaAndCervezaIdOrderByNombreAsc(activa, cervezaId);
            }
        }
        if (activa == null && cervezaId == null) {
            return recetaRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(termino);
        } else if (activa != null && cervezaId == null) {
            return recetaRepository.findByActivaAndNombreContainingIgnoreCaseOrderByNombreAsc(activa, termino);
        } else if (activa == null) {
            return recetaRepository.findByCervezaIdAndNombreContainingIgnoreCaseOrderByNombreAsc(cervezaId, termino);
        }
        return recetaRepository.findByActivaAndCervezaIdAndNombreContainingIgnoreCaseOrderByNombreAsc(
                activa, cervezaId, termino
        );
    }

    public RecetaResponse obtenerPorId(Long id) {
        Receta receta = recetaRepository.findWithInsumosById(id)
                .orElseThrow(() -> new RecetaNotFoundException(id));
        CervezaResponse cerveza = cervezaService.obtenerPorId(receta.getCervezaId());
        Map<Long, InsumoResponse> insumosPorId = cargarInsumosPorId(receta);
        return RecetaResponse.from(receta, cerveza.nombre(), insumosPorId);
    }

    @Transactional
    public RecetaProduccionDto obtenerRecetaParaProduccionBloqueada(Long recetaId) {
        Receta receta = recetaRepository.findByIdForUpdate(recetaId)
                .orElseThrow(() -> new RecetaNotFoundException(recetaId));
        return construirRecetaProduccionDto(receta);
    }

    public RecetaProduccionDto obtenerRecetaParaProduccion(Long recetaId) {
        Receta receta = recetaRepository.findWithInsumosById(recetaId)
                .orElseThrow(() -> new RecetaNotFoundException(recetaId));
        return construirRecetaProduccionDto(receta);
    }

    private RecetaProduccionDto construirRecetaProduccionDto(Receta receta) {
        CervezaResponse cerveza = cervezaService.obtenerPorId(receta.getCervezaId());
        Map<Long, InsumoResponse> insumosPorId = cargarInsumosPorId(receta);

        List<RecetaInsumoProduccionDto> insumosDto = receta.getInsumos().stream()
                .sorted(Comparator.comparing(RecetaInsumo::getInsumoId))
                .map(ri -> {
                    InsumoResponse insumo = insumosPorId.get(ri.getInsumoId());
                    String insumoNombre = insumo != null ? insumo.nombre() : null;
                    String unidadMedida = insumo != null ? insumo.unidadMedida().getCodigo() : null;
                    return new RecetaInsumoProduccionDto(
                            ri.getInsumoId(),
                            insumoNombre,
                            unidadMedida,
                            ri.getCantidad()
                    );
                })
                .toList();

        return new RecetaProduccionDto(
                receta.getId(),
                receta.getNombre(),
                receta.getCervezaId(),
                cerveza.nombre(),
                receta.getLitrosRendimiento(),
                receta.isActiva(),
                insumosDto
        );
    }

    @Transactional
    public RecetaResponse crear(RecetaRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de receta es obligatoria");
        }
        String nombreNormalizado = normalizarNombre(request.nombre());
        Map<Long, BigDecimal> insumosPorCantidad = validarYConstruirMapaInsumos(request.insumos());

        if (recetaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new RecetaDuplicadaException(nombreNormalizado);
        }

        CervezaResponse cerveza = cervezaService.obtenerPorId(request.cervezaId());
        if (!cerveza.activo()) {
            throw new IllegalArgumentException("La cerveza seleccionada se encuentra inactiva: " + cerveza.nombre());
        }
        Map<Long, InsumoResponse> insumosPorId = validarYObtenerInsumosActivos(insumosPorCantidad.keySet());

        Receta nueva = new Receta(
                nombreNormalizado,
                cerveza.id(),
                request.litrosRendimiento(),
                insumosPorCantidad
        );
        Receta guardada = recetaRepository.saveAndFlush(nueva);
        return RecetaResponse.from(guardada, cerveza.nombre(), insumosPorId);
    }

    @Transactional
    public RecetaResponse actualizar(Long id, RecetaRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de receta es obligatoria");
        }
        Receta receta = recetaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecetaNotFoundException(id));

        String nombreNormalizado = normalizarNombre(request.nombre());
        Map<Long, BigDecimal> insumosPorCantidad = validarYConstruirMapaInsumos(request.insumos());

        if (recetaRepository.existsByNombreIgnoreCaseAndIdNot(nombreNormalizado, id)) {
            throw new RecetaDuplicadaException(nombreNormalizado);
        }

        CervezaResponse cerveza = cervezaService.obtenerPorId(request.cervezaId());
        if (!cerveza.activo()) {
            throw new IllegalArgumentException("La cerveza seleccionada se encuentra inactiva: " + cerveza.nombre());
        }
        Map<Long, InsumoResponse> insumosPorId = validarYObtenerInsumosActivos(insumosPorCantidad.keySet());

        receta.actualizarMetadatos(nombreNormalizado, cerveza.id(), request.litrosRendimiento());
        receta.reemplazarInsumos(insumosPorCantidad);
        Receta guardada = recetaRepository.saveAndFlush(receta);
        return RecetaResponse.from(guardada, cerveza.nombre(), insumosPorId);
    }

    @Transactional
    public RecetaResponse cambiarEstado(Long id, boolean activa) {
        Receta receta = recetaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecetaNotFoundException(id));
        receta.cambiarEstado(activa);
        Receta guardada = recetaRepository.saveAndFlush(receta);
        CervezaResponse cerveza = cervezaService.obtenerPorId(guardada.getCervezaId());
        Map<Long, InsumoResponse> insumosPorId = cargarInsumosPorId(guardada);
        return RecetaResponse.from(guardada, cerveza.nombre(), insumosPorId);
    }

    private Map<Long, InsumoResponse> cargarInsumosPorId(Receta receta) {
        Set<Long> insumoIds = receta.getInsumos().stream()
                .map(RecetaInsumo::getInsumoId)
                .collect(Collectors.toSet());
        return insumoService.obtenerPorIds(insumoIds);
    }

    private Map<Long, InsumoResponse> validarYObtenerInsumosActivos(Iterable<Long> insumoIds) {
        Map<Long, InsumoResponse> insumosPorId = new LinkedHashMap<>();
        for (Long insumoId : insumoIds) {
            InsumoResponse insumo = insumoService.obtenerPorId(insumoId);
            if (!insumo.activo()) {
                throw new IllegalArgumentException("El insumo seleccionado se encuentra inactivo: " + insumo.nombre());
            }
            insumosPorId.put(insumoId, insumo);
        }
        return insumosPorId;
    }

    private static Map<Long, BigDecimal> validarYConstruirMapaInsumos(List<RecetaInsumoRequest> insumos) {
        if (insumos == null || insumos.isEmpty()) {
            throw new IllegalArgumentException("La receta debe incluir al menos un insumo");
        }
        Map<Long, BigDecimal> mapa = new LinkedHashMap<>();
        for (RecetaInsumoRequest item : insumos) {
            if (item == null || item.insumoId() == null) {
                throw new IllegalArgumentException("El insumo es obligatorio en cada línea de la receta");
            }
            if (mapa.put(item.insumoId(), item.cantidad()) != null) {
                throw new IllegalArgumentException("No se puede repetir el insumoId " + item.insumoId() + " en la receta");
            }
        }
        return mapa;
    }

    private static String normalizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la receta es obligatorio");
        }
        return nombre.trim();
    }
}
