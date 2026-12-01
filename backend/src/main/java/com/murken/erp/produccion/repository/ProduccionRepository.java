package com.murken.erp.produccion.repository;

import com.murken.erp.produccion.domain.Produccion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repositorio interno del módulo {@code produccion}.
 * No debe ser importado fuera de {@code com.murken.erp.produccion}.
 */
public interface ProduccionRepository extends JpaRepository<Produccion, Long>, JpaSpecificationExecutor<Produccion> {

    @Override
    @EntityGraph(attributePaths = "insumos")
    List<Produccion> findAll(Specification<Produccion> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = "insumos")
    Page<Produccion> findAll(Specification<Produccion> spec, Pageable pageable);

    @EntityGraph(attributePaths = "insumos")
    Optional<Produccion> findWithInsumosById(Long id);
}
