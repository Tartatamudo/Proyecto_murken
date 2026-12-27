package com.murken.erp.barriles.service;

import com.murken.erp.barriles.domain.BarrilStock;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.repository.BarrilStockRepository;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.kardex.service.KardexBarrilLookup;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.jpa.domain.Specification;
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
        return mapear(barrilStockRepository.findAll());
    }

    @Override
    public Map<Long, KardexBarrilInfo> obtenerPorIds(Collection<Long> barrilStockIds) {
        if (barrilStockIds == null || barrilStockIds.isEmpty()) {
            return Map.of();
        }
        return mapear(barrilStockRepository.findAllById(barrilStockIds));
    }

    @Override
    public List<Long> buscarBarrilStockIds(Long cervezaId, Integer capacidadLitros) {
        CapacidadBarril capacidad = capacidadLitros != null
                ? CapacidadBarril.fromLitros(capacidadLitros)
                : null;
        Specification<BarrilStock> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (cervezaId != null) {
                predicates.add(cb.equal(root.get("cervezaId"), cervezaId));
            }
            if (capacidad != null) {
                predicates.add(cb.equal(root.get("capacidadLitros"), capacidad));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return barrilStockRepository.findAll(spec).stream()
                .map(BarrilStock::getId)
                .toList();
    }

    private Map<Long, KardexBarrilInfo> mapear(List<BarrilStock> barriles) {
        if (barriles.isEmpty()) {
            return Map.of();
        }
        Set<Long> cervezaIds = barriles.stream()
                .map(BarrilStock::getCervezaId)
                .collect(Collectors.toSet());
        Map<Long, String> cervezasPorId = cervezaService.obtenerPorIds(cervezaIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().nombre()));

        Map<Long, KardexBarrilInfo> result = new HashMap<>(barriles.size());
        for (BarrilStock bs : barriles) {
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
}
