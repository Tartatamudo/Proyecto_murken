package com.murken.erp.kardex.repository;

import com.murken.erp.kardex.domain.KardexMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KardexRepository extends JpaRepository<KardexMovimiento, Long> {

    boolean existsByInsumoId(Long insumoId);
}
