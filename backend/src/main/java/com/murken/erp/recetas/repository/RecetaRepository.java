package com.murken.erp.recetas.repository;

import com.murken.erp.recetas.domain.Receta;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
    List<Receta> findByNombreContainingIgnoreCaseOrderByNombreAsc(String q);

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByActivaAndNombreContainingIgnoreCaseOrderByNombreAsc(boolean activa, String q);

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByCervezaIdAndNombreContainingIgnoreCaseOrderByNombreAsc(Long cervezaId, String q);

    @EntityGraph(attributePaths = "insumos")
    List<Receta> findByActivaAndCervezaIdAndNombreContainingIgnoreCaseOrderByNombreAsc(
            boolean activa, Long cervezaId, String q
    );

    @EntityGraph(attributePaths = "insumos")
    Optional<Receta> findWithInsumosById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Receta r WHERE r.id = :id")
    Optional<Receta> findByIdForUpdate(@Param("id") Long id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByInsumos_InsumoId(Long insumoId);
}
