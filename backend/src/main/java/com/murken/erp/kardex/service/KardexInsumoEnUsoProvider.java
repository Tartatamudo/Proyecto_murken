package com.murken.erp.kardex.service;

import com.murken.erp.insumos.service.InsumoEnUsoProvider;
import com.murken.erp.kardex.repository.KardexRepository;
import org.springframework.stereotype.Component;

@Component
public class KardexInsumoEnUsoProvider implements InsumoEnUsoProvider {

    private final KardexRepository kardexRepository;

    public KardexInsumoEnUsoProvider(KardexRepository kardexRepository) {
        this.kardexRepository = kardexRepository;
    }

    @Override
    public boolean estaEnUso(Long insumoId) {
        return kardexRepository.existsByInsumoId(insumoId);
    }
}
