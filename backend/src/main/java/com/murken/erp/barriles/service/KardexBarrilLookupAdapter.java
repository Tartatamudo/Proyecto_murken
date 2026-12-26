package com.murken.erp.barriles.service;

import com.murken.erp.barriles.domain.BarrilStock;
import com.murken.erp.barriles.repository.BarrilStockRepository;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.kardex.service.KardexBarrilLookup;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class KardexBarrilLookupAdapter implements KardexBarrilLookup {

    private final BarrilStockRepository barrilStockRepository;
    private final CervezaService cervezaService;

    public KardexBarrilLookupAdapter(
            BarrilStockRepository barrilStockRepository,
            CervezaService cervezaService
    ) {
        this.barrilStockRepository = barrilStockRepository;
        this.cervezaService = cervezaService;
    }

    @Override
    public Map<Long, KardexBarrilInfo> obtenerTodos() {
        List<BarrilStock> todos = barrilStockRepository.findAll();
        if (todos.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> cervezasPorId = cervezaService.listar(null, null).stream()
                .collect(Collectors.toMap(CervezaResponse::id, CervezaResponse::nombre));

        Map<Long, KardexBarrilInfo> result = new HashMap<>(todos.size());
        for (BarrilStock bs : todos) {
            result.put(
                    bs.getId(),
                    new KardexBarrilInfo(
                            bs.getId(),
                            bs.getCervezaId(),
                            cervezasPorId.get(bs.getCervezaId()),
                            bs.getCapacidadLitros().getLitros()
                    )
            );
        }
        return result;
    }

    @Override
    public List<Long> buscarBarrilStockIds(Long cervezaId, Integer capacidadLitros) {
        return barrilStockRepository.findAll().stream()
                .filter(bs -> cervezaId == null || cervezaId.equals(bs.getCervezaId()))
                .filter(bs -> capacidadLitros == null
                        || capacidadLitros.equals(bs.getCapacidadLitros().getLitros()))
                .map(BarrilStock::getId)
                .toList();
    }
}
