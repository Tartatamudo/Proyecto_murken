package com.murken.erp.stock;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.stock.dto.StockBarrilItem;
import com.murken.erp.stock.dto.StockCervezaItem;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.dto.StockInsumoItem;
import com.murken.erp.stock.service.StockService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    private static final OffsetDateTime FECHA_BASE = OffsetDateTime.of(2026, 11, 29, 12, 0, 0, 0, ZoneOffset.UTC);

    @Mock
    private InsumoService insumoService;

    @Mock
    private CervezaService cervezaService;

    @Mock
    private BarrilService barrilService;

    @InjectMocks
    private StockService stockService;

    @Test
    void obtenerStockGlobalSinFiltrosDelegaEnLosTresServiciosAutorizados() {
        when(insumoService.listar(null, null)).thenReturn(List.of(
                insumo(1L, "Malta Pale", UnidadMedida.KG, "25.000", "10.000", true)
        ));
        when(cervezaService.listar(null, null)).thenReturn(List.of(
                cerveza(10L, "Murken IPA", "IPA", "80.000", true)
        ));
        when(barrilService.listarStock(null, null)).thenReturn(List.of(
                barril(100L, 10L, "Murken IPA", 30, 4, "120.000")
        ));

        StockGlobalResponse response = stockService.obtenerStockGlobal();

        assertThat(response.insumos()).hasSize(1);
        StockInsumoItem insumo = response.insumos().getFirst();
        assertThat(insumo.id()).isEqualTo(1L);
        assertThat(insumo.nombre()).isEqualTo("Malta Pale");
        assertThat(insumo.unidadMedida()).isEqualTo("kg");
        assertThat(insumo.stockActual()).isEqualByComparingTo("25.000");
        assertThat(insumo.stockMinimo()).isEqualByComparingTo("10.000");
        assertThat(insumo.activo()).isTrue();
        assertThat(insumo.enAlerta()).isFalse();
        assertThat(insumo.updatedAt()).isEqualTo(FECHA_BASE);

        assertThat(response.cervezas()).hasSize(1);
        StockCervezaItem cerveza = response.cervezas().getFirst();
        assertThat(cerveza.id()).isEqualTo(10L);
        assertThat(cerveza.nombre()).isEqualTo("Murken IPA");
        assertThat(cerveza.estilo()).isEqualTo("IPA");
        assertThat(cerveza.stockLitros()).isEqualByComparingTo("80.000");
        assertThat(cerveza.activo()).isTrue();

        assertThat(response.barriles()).hasSize(1);
        StockBarrilItem barril = response.barriles().getFirst();
        assertThat(barril.id()).isEqualTo(100L);
        assertThat(barril.cervezaId()).isEqualTo(10L);
        assertThat(barril.cervezaNombre()).isEqualTo("Murken IPA");
        assertThat(barril.capacidadLitros()).isEqualTo(30);
        assertThat(barril.cantidadLlenos()).isEqualTo(4);
        assertThat(barril.litrosEquivalentes()).isEqualByComparingTo("120.000");

        verify(insumoService).listar(null, null);
        verify(cervezaService).listar(null, null);
        verify(barrilService).listarStock(null, null);
        verifyNoMoreInteractions(insumoService, cervezaService, barrilService);
    }

    @Test
    void listarInsumosSoloEnAlertaIncluyeEnMinimoYBajoMinimoYExcluyeSobreMinimo() {
        InsumoResponse sobreMinimo = insumo(1L, "Malta Pale", UnidadMedida.KG, "15.000", "10.000", true);
        InsumoResponse enMinimo = insumo(2L, "Lúpulo Citra", UnidadMedida.G, "500.000", "500.000", true);
        InsumoResponse bajoMinimo = insumo(3L, "Levadura US-05", UnidadMedida.UNIDAD, "2.000", "5.000", true);

        when(insumoService.listar(Boolean.TRUE, "a"))
                .thenReturn(List.of(sobreMinimo, enMinimo, bajoMinimo));

        List<StockInsumoItem> resultado = stockService.listarInsumos(true, true, "a");

        assertThat(resultado)
                .extracting(StockInsumoItem::id, StockInsumoItem::unidadMedida, StockInsumoItem::enAlerta)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(2L, "g", true),
                        org.assertj.core.groups.Tuple.tuple(3L, "unidad", true)
                );

        verify(insumoService).listar(Boolean.TRUE, "a");
        verifyNoInteractions(cervezaService, barrilService);
    }

    @Test
    void listarInsumosYCervezasConSoloActivosFalsePasanNullAlServicio() {
        when(insumoService.listar(null, "malta")).thenReturn(List.of(
                insumo(1L, "Malta Inactiva", UnidadMedida.KG, "0.000", "5.000", false)
        ));
        when(cervezaService.listar(null, "stout")).thenReturn(List.of(
                cerveza(2L, "Stout Inactiva", "Stout", "0.000", false)
        ));

        List<StockInsumoItem> insumos = stockService.listarInsumos(false, false, "malta");
        List<StockCervezaItem> cervezas = stockService.listarCervezas(false, "stout");

        assertThat(insumos).hasSize(1);
        assertThat(insumos.getFirst().activo()).isFalse();
        assertThat(cervezas).hasSize(1);
        assertThat(cervezas.getFirst().activo()).isFalse();

        verify(insumoService).listar(null, "malta");
        verify(cervezaService).listar(null, "stout");
    }

    @Test
    void listarCervezasConSoloActivosTruePasaBooleanTrue() {
        when(cervezaService.listar(Boolean.TRUE, "ipa")).thenReturn(List.of(
                cerveza(1L, "Murken IPA", "IPA", "45.500", true)
        ));

        List<StockCervezaItem> cervezas = stockService.listarCervezas(true, "ipa");

        assertThat(cervezas).hasSize(1);
        assertThat(cervezas.getFirst().stockLitros()).isEqualByComparingTo("45.500");
        verify(cervezaService).listar(Boolean.TRUE, "ipa");
        verifyNoInteractions(insumoService, barrilService);
    }

    @Test
    void listarBarrilesConCapacidadesValidasYFiltroQCaseInsensitive() {
        when(barrilService.listarStock(10L, CapacidadBarril.L20)).thenReturn(List.of(
                barril(1L, 10L, "Murken IPA", 20, 2, "40.000")
        ));
        when(cervezaService.listar(null, "ipa")).thenReturn(List.of(
                cerveza(10L, "Murken IPA", "IPA", "45.000", true)
        ));
        when(barrilService.listarStockPorCervezas(java.util.Set.of(10L), CapacidadBarril.L30)).thenReturn(List.of(
                barril(2L, 10L, "Murken IPA", 30, 3, "90.000")
        ));
        when(cervezaService.listar(null, "STOUT")).thenReturn(List.of(
                cerveza(20L, "Patagonia Stout", "Stout", "80.000", true)
        ));
        when(barrilService.listarStockPorCervezas(java.util.Set.of(20L), CapacidadBarril.L50)).thenReturn(List.of(
                barril(4L, 20L, "Patagonia Stout", 50, 2, "100.000")
        ));

        List<StockBarrilItem> barriles20 = stockService.listarBarriles(10L, 20, null);
        List<StockBarrilItem> barriles30 = stockService.listarBarriles(null, 30, "  ipa ");
        List<StockBarrilItem> barriles50 = stockService.listarBarriles(20L, 50, "STOUT");

        assertThat(barriles20).hasSize(1);
        assertThat(barriles30).extracting(StockBarrilItem::cervezaNombre).containsExactly("Murken IPA");
        assertThat(barriles50).extracting(StockBarrilItem::capacidadLitros).containsExactly(50);

        verify(barrilService).listarStock(10L, CapacidadBarril.L20);
        verify(barrilService).listarStockPorCervezas(java.util.Set.of(10L), CapacidadBarril.L30);
        verify(barrilService).listarStockPorCervezas(java.util.Set.of(20L), CapacidadBarril.L50);
    }

    @Test
    void stockServiceDeclaraTransactionalReadOnlyConAislamientoRepeatableRead() {
        Transactional transactional = StockService.class.getAnnotation(Transactional.class);
        assertThat(transactional).isNotNull();
        assertThat(transactional.readOnly()).isTrue();
        assertThat(transactional.isolation()).isEqualTo(Isolation.REPEATABLE_READ);
    }

    @Test
    void listarBarrilesConCapacidadInvalidaLanzaIllegalArgumentExceptionSinConsultarServicio() {
        assertThatThrownBy(() -> stockService.listarBarriles(null, 25, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("25");

        verifyNoInteractions(barrilService, insumoService, cervezaService);
    }

    private static InsumoResponse insumo(
            Long id,
            String nombre,
            UnidadMedida unidadMedida,
            String stockActual,
            String stockMinimo,
            boolean activo
    ) {
        BigDecimal actual = new BigDecimal(stockActual);
        BigDecimal minimo = new BigDecimal(stockMinimo);
        return new InsumoResponse(
                id,
                nombre,
                unidadMedida,
                actual,
                minimo,
                activo,
                actual.compareTo(minimo) <= 0,
                FECHA_BASE,
                FECHA_BASE
        );
    }

    private static CervezaResponse cerveza(
            Long id,
            String nombre,
            String estilo,
            String stockLitros,
            boolean activo
    ) {
        return new CervezaResponse(
                id,
                nombre,
                estilo,
                new BigDecimal(stockLitros),
                activo,
                FECHA_BASE,
                FECHA_BASE
        );
    }

    private static BarrilStockResponse barril(
            Long id,
            Long cervezaId,
            String cervezaNombre,
            int capacidadLitros,
            int cantidadLlenos,
            String litrosEquivalentes
    ) {
        return new BarrilStockResponse(
                id,
                cervezaId,
                cervezaNombre,
                capacidadLitros,
                cantidadLlenos,
                new BigDecimal(litrosEquivalentes),
                FECHA_BASE
        );
    }
}
