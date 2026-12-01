package com.murken.erp.barriles.repository;

import com.murken.erp.barriles.domain.Embarrilado;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmbarriladoRepository extends JpaRepository<Embarrilado, Long>, JpaSpecificationExecutor<Embarrilado> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Embarrilado e WHERE e.id = :id")
    Optional<Embarrilado> findByIdForUpdate(@Param("id") Long id);
}
