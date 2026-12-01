package com.murken.erp.recetas.repository;

import com.murken.erp.recetas.domain.Receta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio interno del módulo {@code recetas}.
 * No debe ser importado fuera de {@code com.murken.erp.recetas}.
 */
public interface RecetaRepository extends JpaRepository<Receta, Long> {

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByActivaOrderByNombreAsc(boolean activa);

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByCervezaIdOrderByNombreAsc(Long cervezaId);

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByActivaAndCervezaIdOrderByNombreAsc(boolean activa, Long cervezaId);

    @EntityGraph(attributePaths = "insumos")
    Optional<Receta> findWithInsumosById(Long id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
