package com.murken.erp.cervezas.repository;

import com.murken.erp.cervezas.domain.Cerveza;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio interno del módulo {@code cervezas}.
 * No debe ser importado fuera de {@code com.murken.erp.cervezas}.
 */
public interface CervezaRepository extends JpaRepository<Cerveza, Long> {

    List<Cerveza> findAllByOrderByNombreAsc();

    List<Cerveza> findByActivoOrderByNombreAsc(boolean activo);

    List<Cerveza> findByNombreContainingIgnoreCaseOrderByNombreAsc(String q);

    List<Cerveza> findByActivoAndNombreContainingIgnoreCaseOrderByNombreAsc(boolean activo, String q);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cerveza c WHERE c.id = :id")
    Optional<Cerveza> findByIdForUpdate(@Param("id") Long id);
}
