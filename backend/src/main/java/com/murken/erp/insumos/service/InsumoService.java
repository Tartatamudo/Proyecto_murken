package com.murken.erp.insumos.service;

import com.murken.erp.insumos.domain.Insumo;
import com.murken.erp.insumos.domain.InsumoDuplicadoException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.InsumoStockModificadoEvent;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.repository.InsumoRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InsumoService {

    private final InsumoRepository insumoRepository;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private EntityManager entityManager;

    public InsumoService(InsumoRepository insumoRepository, ApplicationEventPublisher eventPublisher) {
        this.insumoRepository = insumoRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<InsumoResponse> listar(Boolean activo, String q) {
        String termino = (q == null || q.isBlank()) ? null : q.trim();
        List<Insumo> insumos;
        if (activo == null && termino == null) {
            insumos = insumoRepository.findAllByOrderByNombreAsc();
        } else if (activo != null && termino == null) {
            insumos = insumoRepository.findByActivoOrderByNombreAsc(activo);
        } else if (activo == null) {
            insumos = insumoRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(termino);
        } else {
            insumos = insumoRepository.findByActivoAndNombreContainingIgnoreCaseOrderByNombreAsc(activo, termino);
        }
        return insumos.stream()
                .map(InsumoResponse::from)
                .toList();
    }

    public InsumoResponse obtenerPorId(Long id) {
        Insumo insumo = insumoRepository.findById(id)
                .orElseThrow(() -> new InsumoNotFoundException(id));
        return InsumoResponse.from(insumo);
    }

    @Transactional
    public InsumoResponse obtenerBloqueado(Long id) {
        Insumo insumo = cargarBloqueado(id);
        return InsumoResponse.from(insumo);
    }

    @Transactional
    public InsumoResponse crear(InsumoRequest request) {
        String nombreNormalizado = request.nombre().trim();
        if (insumoRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new InsumoDuplicadoException(nombreNormalizado);
        }

        Insumo insumo = new Insumo(nombreNormalizado, request.unidadMedida(), request.stockMinimo());
        Insumo guardado = insumoRepository.saveAndFlush(insumo);
        publicarStockModificado(guardado);
        return InsumoResponse.from(guardado);
    }

    @Transactional
    public InsumoResponse actualizar(Long id, InsumoRequest request) {
        Insumo insumo = cargarBloqueado(id);

        String nombreNormalizado = request.nombre().trim();
        if (insumoRepository.existsByNombreIgnoreCaseAndIdNot(nombreNormalizado, id)) {
            throw new InsumoDuplicadoException(nombreNormalizado);
        }

        insumo.actualizarMetadatos(nombreNormalizado, request.unidadMedida(), request.stockMinimo());
        Insumo guardado = insumoRepository.saveAndFlush(insumo);
        publicarStockModificado(guardado);
        return InsumoResponse.from(guardado);
    }

    @Transactional
    public InsumoResponse cambiarEstado(Long id, boolean activo) {
        Insumo insumo = cargarBloqueado(id);
        insumo.cambiarEstado(activo);
        Insumo guardado = insumoRepository.saveAndFlush(insumo);
        return InsumoResponse.from(guardado);
    }

    @Transactional
    public InsumoResponse aumentarStock(Long insumoId, BigDecimal cantidad) {
        validarCantidadPositiva(cantidad, "La cantidad a aumentar debe ser mayor a 0");
        Insumo insumo = cargarBloqueado(insumoId);
        insumo.aumentarStock(cantidad);
        Insumo guardado = insumoRepository.saveAndFlush(insumo);
        publicarStockModificado(guardado);
        return InsumoResponse.from(guardado);
    }

    @Transactional
    public InsumoResponse descontarStock(Long insumoId, BigDecimal cantidad) {
        validarCantidadPositiva(cantidad, "La cantidad a descontar debe ser mayor a 0");
        Insumo insumo = cargarBloqueado(insumoId);
        insumo.descontarStock(cantidad);
        Insumo guardado = insumoRepository.saveAndFlush(insumo);
        publicarStockModificado(guardado);
        return InsumoResponse.from(guardado);
    }

    private Insumo cargarBloqueado(Long id) {
        Insumo insumo = insumoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new InsumoNotFoundException(id));
        if (entityManager != null && entityManager.contains(insumo)) {
            // Si el insumo ya estaba en la caché de primer nivel (p. ej. lectura previa en la misma tx),
            // refrescar bajo el bloqueo FOR UPDATE garantiza leer el último saldo confirmado en PostgreSQL.
            entityManager.refresh(insumo);
        }
        return insumo;
    }

    private void publicarStockModificado(Insumo insumo) {
        eventPublisher.publishEvent(new InsumoStockModificadoEvent(
                insumo.getId(),
                insumo.getStockActual(),
                insumo.getStockMinimo()
        ));
    }

    private static void validarCantidadPositiva(BigDecimal cantidad, String mensajeError) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
    }
}
