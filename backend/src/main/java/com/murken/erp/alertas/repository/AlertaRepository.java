package com.murken.erp.alertas.repository;

import com.murken.erp.alertas.domain.AlertaStock;
import com.murken.erp.alertas.domain.EstadoAlerta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio interno del módulo {@code alertas}.
 * No debe ser importado fuera de {@code com.murken.erp.alertas}.
 */
public interface AlertaRepository extends JpaRepository<AlertaStock, Long> {

    Optional<AlertaStock> findByActivaInsumoId(Long insumoId);

    List<AlertaStock> findAllByOrderByCreadaEnDescIdDesc();

    List<AlertaStock> findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta estado);

    Page<AlertaStock> findAllByOrderByCreadaEnDescIdDesc(Pageable pageable);

    Page<AlertaStock> findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta estado, Pageable pageable);

    long countByEstado(EstadoAlerta estado);
}
