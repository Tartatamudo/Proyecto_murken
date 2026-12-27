package com.murken.erp.cervezas.service;

import com.murken.erp.cervezas.domain.Cerveza;
import com.murken.erp.cervezas.domain.CervezaDuplicadaException;
import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.repository.CervezaRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CervezaService {

    private final CervezaRepository cervezaRepository;
    private final EntityManager entityManager;

    public CervezaService(CervezaRepository cervezaRepository, EntityManager entityManager) {
        this.cervezaRepository = cervezaRepository;
        this.entityManager = entityManager;
    }

    public List<CervezaResponse> listar(Boolean activo, String q) {
        String termino = (q == null || q.isBlank()) ? null : q.trim();
        List<Cerveza> cervezas;
        if (activo == null && termino == null) {
            cervezas = cervezaRepository.findAllByOrderByNombreAsc();
        } else if (activo != null && termino == null) {
            cervezas = cervezaRepository.findByActivoOrderByNombreAsc(activo);
        } else if (activo == null) {
            cervezas = cervezaRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(termino);
        } else {
            cervezas = cervezaRepository.findByActivoAndNombreContainingIgnoreCaseOrderByNombreAsc(activo, termino);
        }
        return cervezas.stream()
                .map(CervezaResponse::from)
                .toList();
    }

    public CervezaResponse obtenerPorId(Long id) {
        Cerveza cerveza = cervezaRepository.findById(id)
                .orElseThrow(() -> new CervezaNotFoundException(id));
        return CervezaResponse.from(cerveza);
    }

    public Map<Long, CervezaResponse> obtenerPorIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return cervezaRepository.findAllById(ids).stream()
                .map(CervezaResponse::from)
                .collect(Collectors.toMap(CervezaResponse::id, Function.identity()));
    }

    @Transactional
    public CervezaResponse obtenerBloqueada(Long id) {
        Cerveza cerveza = cargarBloqueada(id);
        return CervezaResponse.from(cerveza);
    }

    @Transactional
    public CervezaResponse crear(CervezaRequest request) {
        String nombreNormalizado = request.nombre().trim();
        if (cervezaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new CervezaDuplicadaException(nombreNormalizado);
        }

        String estiloNormalizado = normalizarEstilo(request.estilo());
        Cerveza cerveza = new Cerveza(nombreNormalizado, estiloNormalizado);
        Cerveza guardada = cervezaRepository.saveAndFlush(cerveza);
        return CervezaResponse.from(guardada);
    }

    @Transactional
    public CervezaResponse actualizar(Long id, CervezaRequest request) {
        Cerveza cerveza = cargarBloqueada(id);

        String nombreNormalizado = request.nombre().trim();
        if (cervezaRepository.existsByNombreIgnoreCaseAndIdNot(nombreNormalizado, id)) {
            throw new CervezaDuplicadaException(nombreNormalizado);
        }

        String estiloNormalizado = normalizarEstilo(request.estilo());
        cerveza.actualizarMetadatos(nombreNormalizado, estiloNormalizado);
        Cerveza guardada = cervezaRepository.saveAndFlush(cerveza);
        return CervezaResponse.from(guardada);
    }

    @Transactional
    public CervezaResponse cambiarEstado(Long id, boolean activo) {
        Cerveza cerveza = cargarBloqueada(id);
        cerveza.cambiarEstado(activo);
        Cerveza guardada = cervezaRepository.saveAndFlush(cerveza);
        return CervezaResponse.from(guardada);
    }

    @Transactional
    public CervezaResponse aumentarStockLitros(Long cervezaId, BigDecimal litros) {
        validarLitrosPositivos(litros, "Los litros a aumentar deben ser mayor a 0");
        Cerveza cerveza = cargarBloqueada(cervezaId);
        cerveza.aumentarStockLitros(litros);
        Cerveza guardada = cervezaRepository.saveAndFlush(cerveza);
        return CervezaResponse.from(guardada);
    }

    @Transactional
    public CervezaResponse descontarStockLitros(Long cervezaId, BigDecimal litros) {
        validarLitrosPositivos(litros, "Los litros a descontar deben ser mayor a 0");
        Cerveza cerveza = cargarBloqueada(cervezaId);
        cerveza.descontarStockLitros(litros);
        Cerveza guardada = cervezaRepository.saveAndFlush(cerveza);
        return CervezaResponse.from(guardada);
    }

    private Cerveza cargarBloqueada(Long id) {
        Cerveza cerveza = cervezaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CervezaNotFoundException(id));
        if (entityManager != null && entityManager.contains(cerveza)) {
            // Si la cerveza ya estaba en la caché de primer nivel (p. ej. lectura previa en la misma tx),
            // refrescar bajo el bloqueo FOR UPDATE garantiza leer el último saldo confirmado en PostgreSQL.
            entityManager.refresh(cerveza);
        }
        return cerveza;
    }

    private static String normalizarEstilo(String estilo) {
        return (estilo == null || estilo.isBlank()) ? null : estilo.trim();
    }

    private static void validarLitrosPositivos(BigDecimal litros, String mensajeError) {
        if (litros == null
                || litros.compareTo(BigDecimal.ZERO) <= 0
                || litros.setScale(3, RoundingMode.HALF_UP).compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
    }
}
