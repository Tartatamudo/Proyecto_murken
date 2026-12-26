package com.murken.erp.kardex.service;

import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.KardexMovimiento;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.dto.KardexPageResponse;
import com.murken.erp.kardex.repository.KardexQueryRepository;
import com.murken.erp.kardex.repository.KardexQueryRepository.KardexRawPage;
import com.murken.erp.kardex.repository.KardexQueryRepository.KardexRawRow;
import com.murken.erp.kardex.repository.KardexRepository;
import com.murken.erp.kardex.service.KardexBarrilLookup.KardexBarrilInfo;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    private final InsumoService insumoService;
    private final CervezaService cervezaService;
    private final KardexBarrilLookup kardexBarrilLookup;

    public KardexService(
            KardexRepository kardexRepository,
            KardexQueryRepository kardexQueryRepository,
            InsumoService insumoService,
            CervezaService cervezaService,
            KardexBarrilLookup kardexBarrilLookup
    ) {
        this.kardexRepository = kardexRepository;
        this.kardexQueryRepository = kardexQueryRepository;
        this.insumoService = insumoService;
        this.cervezaService = cervezaService;
        this.kardexBarrilLookup = kardexBarrilLookup;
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

        List<Long> barrilStockIdsFiltro = null;
        if (filtroEfectivo.cervezaId() != null || filtroEfectivo.capacidadBarrilLitros() != null) {
            barrilStockIdsFiltro = kardexBarrilLookup.buscarBarrilStockIds(
                    filtroEfectivo.cervezaId(),
                    filtroEfectivo.capacidadBarrilLitros()
            );
        }

        KardexRawPage rawPage = kardexQueryRepository.buscar(filtroEfectivo, barrilStockIdsFiltro, page, size);
        if (rawPage.totalElements() == 0L) {
            return new KardexPageResponse(List.of(), page, size, 0L, 0, page == 0, true);
        }

        List<KardexMovimientoResponse> content = enriquecer(rawPage.content());
        int totalPages = (int) ((rawPage.totalElements() + size - 1) / size);
        return new KardexPageResponse(
                content,
                page,
                size,
                rawPage.totalElements(),
                totalPages,
                page == 0,
                page >= totalPages - 1
        );
    }

    public List<KardexMovimientoResponse> listarRecientes(int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("El límite de movimientos recientes debe ser mayor a 0");
        }
        int limiteAcotado = Math.min(limite, MAX_RECIENTES);
        return enriquecer(kardexQueryRepository.listarRecientes(limiteAcotado));
    }

    private KardexMovimientoResponse registrarMovimiento(KardexMovimiento movimiento) {
        KardexMovimiento guardado = kardexRepository.saveAndFlush(movimiento);
        return kardexQueryRepository.buscarPorId(guardado.getId())
                .map(row -> enriquecer(List.of(row)).getFirst())
                .orElseGet(() -> respuestaBasica(guardado));
    }

    private List<KardexMovimientoResponse> enriquecer(List<KardexRawRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        boolean needsInsumos = rows.stream().anyMatch(r -> r.insumoId() != null);
        boolean needsCervezas = rows.stream().anyMatch(r -> r.cervezaId() != null);
        boolean needsBarriles = rows.stream().anyMatch(r -> r.barrilStockId() != null);

        Map<Long, InsumoResponse> insumos = needsInsumos
                ? insumoService.listar(null, null).stream()
                        .collect(Collectors.toMap(InsumoResponse::id, Function.identity()))
                : Map.of();
        Map<Long, CervezaResponse> cervezas = needsCervezas
                ? cervezaService.listar(null, null).stream()
                        .collect(Collectors.toMap(CervezaResponse::id, Function.identity()))
                : Map.of();
        Map<Long, KardexBarrilInfo> barriles = needsBarriles
                ? kardexBarrilLookup.obtenerTodos()
                : Map.of();

        return rows.stream().map(row -> {
            Integer capacidadBarrilLitros = null;
            String itemNombre = null;
            String unidadMedida = null;

            switch (row.itemTipo()) {
                case INSUMO -> {
                    InsumoResponse insumo = insumos.get(row.insumoId());
                    if (insumo != null) {
                        itemNombre = insumo.nombre();
                        unidadMedida = insumo.unidadMedida().getCodigo();
                    }
                }
                case CERVEZA -> {
                    CervezaResponse cerveza = cervezas.get(row.cervezaId());
                    itemNombre = cerveza != null ? cerveza.nombre() : null;
                    unidadMedida = "L";
                }
                case BARRIL -> {
                    KardexBarrilInfo barril = barriles.get(row.barrilStockId());
                    if (barril != null) {
                        capacidadBarrilLitros = barril.capacidadLitros();
                        itemNombre = barril.cervezaNombre() != null && barril.capacidadLitros() != null
                                ? barril.cervezaNombre() + " (Barril " + barril.capacidadLitros() + " L)"
                                : null;
                    }
                    unidadMedida = "barril";
                }
            }

            return new KardexMovimientoResponse(
                    row.id(),
                    row.fecha(),
                    row.itemTipo(),
                    row.insumoId(),
                    row.cervezaId(),
                    row.barrilStockId(),
                    capacidadBarrilLitros,
                    itemNombre,
                    unidadMedida,
                    row.tipoMovimiento(),
                    row.origenTipo(),
                    row.origenId(),
                    row.cantidad(),
                    row.saldoResultante(),
                    row.descripcion()
            );
        }).toList();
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
