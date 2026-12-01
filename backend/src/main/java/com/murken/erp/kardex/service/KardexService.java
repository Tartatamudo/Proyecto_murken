package com.murken.erp.kardex.service;

import com.murken.erp.kardex.domain.KardexMovimiento;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.dto.KardexPageResponse;
import com.murken.erp.kardex.repository.KardexQueryRepository;
import com.murken.erp.kardex.repository.KardexRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class KardexService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_RECIENTES = 50;
    private static final Set<Integer> CAPACIDADES_BARRIL_VALIDAS = Set.of(20, 30, 50);

    private final KardexRepository kardexRepository;
    private final KardexQueryRepository kardexQueryRepository;

    public KardexService(KardexRepository kardexRepository, KardexQueryRepository kardexQueryRepository) {
        this.kardexRepository = kardexRepository;
        this.kardexQueryRepository = kardexQueryRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarEntradaInsumo(
            Long insumoId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraInsumo(
                insumoId, TipoMovimientoKardex.ENTRADA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarSalidaInsumo(
            Long insumoId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraInsumo(
                insumoId, TipoMovimientoKardex.SALIDA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarEntradaCerveza(
            Long cervezaId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraCerveza(
                cervezaId, TipoMovimientoKardex.ENTRADA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarSalidaCerveza(
            Long cervezaId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraCerveza(
                cervezaId, TipoMovimientoKardex.SALIDA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarEntradaBarril(
            Long barrilStockId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraBarril(
                barrilStockId, TipoMovimientoKardex.ENTRADA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public KardexMovimientoResponse registrarSalidaBarril(
            Long barrilStockId,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return registrarMovimiento(KardexMovimiento.paraBarril(
                barrilStockId, TipoMovimientoKardex.SALIDA, origenTipo, origenId, cantidad, saldoResultante, descripcion
        ));
    }

    public KardexPageResponse consultar(KardexFiltro filtro, int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("El número de página no puede ser negativo");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("El tamaño de página debe estar entre 1 y " + MAX_PAGE_SIZE);
        }

        KardexFiltro filtroEfectivo = filtro != null
                ? filtro
                : new KardexFiltro(null, null, null, null, null, null, null, null);

        if (filtroEfectivo.capacidadBarrilLitros() != null
                && !CAPACIDADES_BARRIL_VALIDAS.contains(filtroEfectivo.capacidadBarrilLitros())) {
            throw new IllegalArgumentException("La capacidad de barril debe ser 20, 30 o 50 litros");
        }
        if (filtroEfectivo.desde() != null
                && filtroEfectivo.hasta() != null
                && filtroEfectivo.desde().isAfter(filtroEfectivo.hasta())) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        return kardexQueryRepository.buscar(filtroEfectivo, page, size);
    }

    public List<KardexMovimientoResponse> listarRecientes(int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("El límite de movimientos recientes debe ser mayor a 0");
        }
        int limiteAcotado = Math.min(limite, MAX_RECIENTES);
        return kardexQueryRepository.listarRecientes(limiteAcotado);
    }

    private KardexMovimientoResponse registrarMovimiento(KardexMovimiento movimiento) {
        KardexMovimiento guardado = kardexRepository.saveAndFlush(movimiento);
        return kardexQueryRepository.buscarPorId(guardado.getId())
                .orElseGet(() -> respuestaBasica(guardado));
    }

    private static KardexMovimientoResponse respuestaBasica(KardexMovimiento movimiento) {
        String unidadMedida = switch (movimiento.getItemTipo()) {
            case INSUMO -> null;
            case CERVEZA -> "L";
            case BARRIL -> "barril";
        };
        return new KardexMovimientoResponse(
                movimiento.getId(),
                movimiento.getFecha(),
                movimiento.getItemTipo(),
                movimiento.getInsumoId(),
                movimiento.getCervezaId(),
                movimiento.getBarrilStockId(),
                null,
                null,
                unidadMedida,
                movimiento.getTipoMovimiento(),
                movimiento.getOrigenTipo(),
                movimiento.getOrigenId(),
                movimiento.getCantidad(),
                movimiento.getSaldoResultante(),
                movimiento.getDescripcion()
        );
    }
}
