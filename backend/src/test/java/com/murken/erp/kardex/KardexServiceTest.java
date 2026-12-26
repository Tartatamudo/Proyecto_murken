package com.murken.erp.kardex;

import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.KardexMovimiento;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexFiltro;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.repository.KardexQueryRepository;
import com.murken.erp.kardex.repository.KardexRepository;
import com.murken.erp.kardex.service.KardexService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KardexServiceTest {

    @Mock
    private KardexRepository kardexRepository;

    @Mock
    private KardexQueryRepository kardexQueryRepository;

    @InjectMocks
    private KardexService kardexService;

    @Test
    void registrarLosSeisTiposDeMovimientoPersisteConEscalaTresYReferenciaExclusiva() {
        when(kardexRepository.saveAndFlush(any(KardexMovimiento.class))).thenAnswer(invocation -> {
            KardexMovimiento m = invocation.getArgument(0);
            ReflectionTestUtils.setField(m, "id", 10L);
            return m;
        });
        when(kardexQueryRepository.buscarPorId(10L)).thenReturn(Optional.empty());

        KardexMovimientoResponse entradaInsumo = kardexService.registrarEntradaInsumo(
                1L, OrigenMovimientoKardex.COMPRA, 101L,
                new BigDecimal("25.5"), new BigDecimal("25.5"), "  Compra inicial  "
        );
        KardexMovimientoResponse salidaInsumo = kardexService.registrarSalidaInsumo(
                1L, OrigenMovimientoKardex.PRODUCCION, 201L,
                new BigDecimal("5.5"), new BigDecimal("20.0004"), "   "
        );
        KardexMovimientoResponse entradaCerveza = kardexService.registrarEntradaCerveza(
                2L, OrigenMovimientoKardex.PRODUCCION, 201L,
                new BigDecimal("100"), new BigDecimal("100"), "Cocción #1"
        );
        KardexMovimientoResponse salidaCerveza = kardexService.registrarSalidaCerveza(
                2L, OrigenMovimientoKardex.EMBARRILADO, 301L,
                new BigDecimal("60"), new BigDecimal("40"), "Embarrilado"
        );
        KardexMovimientoResponse entradaBarril = kardexService.registrarEntradaBarril(
                3L, OrigenMovimientoKardex.EMBARRILADO, 301L,
                new BigDecimal("2"), new BigDecimal("2"), "Barriles 30L"
        );
        KardexMovimientoResponse salidaBarril = kardexService.registrarSalidaBarril(
                3L, OrigenMovimientoKardex.VENTA, 401L,
                new BigDecimal("2"), BigDecimal.ZERO, "Venta total"
        );

        ArgumentCaptor<KardexMovimiento> captor = ArgumentCaptor.forClass(KardexMovimiento.class);
        verify(kardexRepository, times(6)).saveAndFlush(captor.capture());

        List<KardexMovimiento> guardados = captor.getAllValues();
        assertThat(guardados).hasSize(6);

        assertThat(guardados.get(0).getItemTipo()).isEqualTo(ItemTipoKardex.INSUMO);
        assertThat(guardados.get(0).getInsumoId()).isEqualTo(1L);
        assertThat(guardados.get(0).getCervezaId()).isNull();
        assertThat(guardados.get(0).getBarrilStockId()).isNull();
        assertThat(guardados.get(0).getTipoMovimiento()).isEqualTo(TipoMovimientoKardex.ENTRADA);
        assertThat(guardados.get(0).getCantidad()).isEqualByComparingTo("25.500");
        assertThat(guardados.get(0).getCantidad().scale()).isEqualTo(3);
        assertThat(guardados.get(0).getDescripcion()).isEqualTo("Compra inicial");
        assertThat(guardados.get(0).getFecha()).isNotNull();

        assertThat(guardados.get(1).getTipoMovimiento()).isEqualTo(TipoMovimientoKardex.SALIDA);
        assertThat(guardados.get(1).getSaldoResultante()).isEqualByComparingTo("20.000");
        assertThat(guardados.get(1).getSaldoResultante().scale()).isEqualTo(3);
        assertThat(guardados.get(1).getDescripcion()).isNull();

        assertThat(guardados.get(2).getItemTipo()).isEqualTo(ItemTipoKardex.CERVEZA);
        assertThat(guardados.get(2).getCervezaId()).isEqualTo(2L);
        assertThat(guardados.get(2).getInsumoId()).isNull();
        assertThat(guardados.get(2).getBarrilStockId()).isNull();
        assertThat(entradaCerveza.unidadMedida()).isEqualTo("L");

        assertThat(guardados.get(3).getTipoMovimiento()).isEqualTo(TipoMovimientoKardex.SALIDA);
        assertThat(salidaCerveza.itemTipo()).isEqualTo(ItemTipoKardex.CERVEZA);

        assertThat(guardados.get(4).getItemTipo()).isEqualTo(ItemTipoKardex.BARRIL);
        assertThat(guardados.get(4).getBarrilStockId()).isEqualTo(3L);
        assertThat(guardados.get(4).getInsumoId()).isNull();
        assertThat(guardados.get(4).getCervezaId()).isNull();
        assertThat(entradaBarril.unidadMedida()).isEqualTo("barril");

        assertThat(guardados.get(5).getSaldoResultante()).isEqualByComparingTo("0.000");
        assertThat(salidaBarril.saldoResultante()).isEqualByComparingTo("0.000");
        assertThat(entradaInsumo.id()).isEqualTo(10L);
        assertThat(salidaInsumo.descripcion()).isNull();
    }

    @Test
    void rechazaViolacionesDeConstraintXor() {
        assertThatThrownBy(() -> KardexMovimiento.crear(
                ItemTipoKardex.INSUMO, null, null, null,
                TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> KardexMovimiento.crear(
                ItemTipoKardex.INSUMO, 1L, 2L, null,
                TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> KardexMovimiento.crear(
                ItemTipoKardex.CERVEZA, 1L, 2L, 3L,
                TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.PRODUCCION, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> KardexMovimiento.crear(
                ItemTipoKardex.INSUMO, null, 2L, null,
                TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> KardexMovimiento.crear(
                null, 1L, null, null,
                TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> KardexMovimiento.paraInsumo(
                0L, TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA, 1L,
                BigDecimal.ONE, BigDecimal.ONE, null
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaCantidadNoPositivaSaldoNegativoYOrigenInvalido() {
        assertThatThrownBy(() -> kardexService.registrarEntradaInsumo(
                1L, OrigenMovimientoKardex.COMPRA, 1L, BigDecimal.ZERO, BigDecimal.TEN, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaInsumo(
                1L, OrigenMovimientoKardex.COMPRA, 1L, new BigDecimal("-1.000"), BigDecimal.TEN, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaInsumo(
                1L, OrigenMovimientoKardex.COMPRA, 1L, new BigDecimal("0.0001"), BigDecimal.TEN, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarSalidaCerveza(
                1L, OrigenMovimientoKardex.VENTA, 1L, BigDecimal.TEN, new BigDecimal("-0.001"), null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarSalidaCerveza(
                1L, OrigenMovimientoKardex.VENTA, 1L, BigDecimal.TEN, null, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaBarril(
                1L, null, 1L, BigDecimal.ONE, BigDecimal.ONE, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaBarril(
                1L, OrigenMovimientoKardex.EMBARRILADO, 0L, BigDecimal.ONE, BigDecimal.ONE, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaBarril(
                1L, OrigenMovimientoKardex.EMBARRILADO, null, BigDecimal.ONE, BigDecimal.ONE, null
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> kardexService.registrarEntradaInsumo(
                1L, OrigenMovimientoKardex.COMPRA, 1L, BigDecimal.ONE, BigDecimal.ONE, "x".repeat(256)
        )).isInstanceOf(IllegalArgumentException.class);

        verify(kardexRepository, never()).saveAndFlush(any());
    }

    @Test
    void listarRecientesValidaLimiteYAcotaAMaximoCincuenta() {
        when(kardexQueryRepository.listarRecientes(15)).thenReturn(List.of());
        when(kardexQueryRepository.listarRecientes(50)).thenReturn(List.of());

        kardexService.listarRecientes(15);
        verify(kardexQueryRepository).listarRecientes(15);

        kardexService.listarRecientes(120);
        verify(kardexQueryRepository).listarRecientes(50);

        assertThatThrownBy(() -> kardexService.listarRecientes(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> kardexService.listarRecientes(-5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void consultarValidaPaginacionCapacidadYRangoDeFechas() {
        assertThatThrownBy(() -> kardexService.consultar(null, -1, 25))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> kardexService.consultar(null, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> kardexService.consultar(null, 0, 101))
                .isInstanceOf(IllegalArgumentException.class);

        KardexFiltro capacidadInvalida = new KardexFiltro(null, null, null, 40, null, null, null, null);
        assertThatThrownBy(() -> kardexService.consultar(capacidadInvalida, 0, 25))
                .isInstanceOf(IllegalArgumentException.class);

        OffsetDateTime desde = OffsetDateTime.of(2026, 11, 29, 12, 0, 0, 0, ZoneOffset.UTC);
        OffsetDateTime hasta = OffsetDateTime.of(2026, 11, 28, 12, 0, 0, 0, ZoneOffset.UTC);
        KardexFiltro rangoInvalido = new KardexFiltro(null, null, null, null, null, null, desde, hasta);
        assertThatThrownBy(() -> kardexService.consultar(rangoInvalido, 0, 25))
                .isInstanceOf(IllegalArgumentException.class);

        verify(kardexQueryRepository, never()).buscar(any(), any(), any(Integer.class), any(Integer.class));
    }
}
