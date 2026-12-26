package com.murken.erp.recetas.service;

import com.murken.erp.insumos.service.InsumoEnUsoProvider;
import com.murken.erp.recetas.repository.RecetaRepository;
import org.springframework.stereotype.Component;

@Component
public class RecetaInsumoEnUsoProvider implements InsumoEnUsoProvider {

    private final RecetaRepository recetaRepository;

    public RecetaInsumoEnUsoProvider(RecetaRepository recetaRepository) {
        this.recetaRepository = recetaRepository;
    }

    @Override
    public boolean estaEnUso(Long insumoId) {
        return recetaRepository.existsByInsumos_InsumoId(insumoId);
    }
}
