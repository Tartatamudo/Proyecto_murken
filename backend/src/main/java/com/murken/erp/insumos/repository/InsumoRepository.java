package com.murken.erp.insumos.repository;

import com.murken.erp.insumos.domain.Insumo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio interno del módulo {@code insumos}.
 * No debe ser importado fuera de {@code com.murken.erp.insumos}.
 */
public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    List<Insumo> findAllByOrderByNombreAsc();

    List<Insumo> findByActivoOrderByNombreAsc(boolean activo);

    List<Insumo> findByNombreContainingIgnoreCaseOrderByNombreAsc(String q);

    List<Insumo> findByActivoAndNombreContainingIgnoreCaseOrderByNombreAsc(boolean activo, String q);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Insumo i WHERE i.id = :id")
    Optional<Insumo> findByIdForUpdate(@Param("id") Long id);
}
