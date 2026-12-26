package com.murken.erp.compras.service;

import com.murken.erp.compras.repository.CompraRepository;
import com.murken.erp.insumos.service.InsumoEnUsoProvider;
import org.springframework.stereotype.Component;

@Component
public class CompraInsumoEnUsoProvider implements InsumoEnUsoProvider {

    private final CompraRepository compraRepository;

    public CompraInsumoEnUsoProvider(CompraRepository compraRepository) {
        this.compraRepository = compraRepository;
    }

    @Override
    public boolean estaEnUso(Long insumoId) {
        return compraRepository.existsByInsumoId(insumoId);
    }
}
