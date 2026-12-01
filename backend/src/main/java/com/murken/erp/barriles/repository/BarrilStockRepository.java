package com.murken.erp.barriles.repository;

import com.murken.erp.barriles.domain.BarrilStock;
import com.murken.erp.barriles.domain.CapacidadBarril;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BarrilStockRepository extends JpaRepository<BarrilStock, Long>, JpaSpecificationExecutor<BarrilStock> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BarrilStock b WHERE b.id = :id")
    Optional<BarrilStock> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BarrilStock b WHERE b.cervezaId = :cervezaId AND b.capacidadLitros = :capacidadLitros")
    Optional<BarrilStock> findByCervezaIdAndCapacidadLitrosForUpdate(
            @Param("cervezaId") Long cervezaId,
            @Param("capacidadLitros") CapacidadBarril capacidadLitros
    );
}
