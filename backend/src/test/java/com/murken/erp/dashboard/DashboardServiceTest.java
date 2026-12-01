package com.murken.erp.dashboard;

import com.murken.erp.alertas.domain.EstadoAlerta;
import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.dashboard.dto.DashboardResponse;
import com.murken.erp.dashboard.service.DashboardService;
import com.murken.erp.kardex.domain.ItemTipoKardex;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.domain.TipoMovimientoKardex;
import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.service.KardexService;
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
class DashboardServiceTest {

    private static final OffsetDateTime FECHA_BASE = OffsetDateTime.of(2026, 11, 29, 15, 0, 0, 0, ZoneOffset.UTC);

    @Mock
    private AlertaService alertaService;

    @Mock
    private StockService stockService;

    @Mock
    private KardexService kardexService;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void obtenerResumenSinArgumentosUsaLimitePorDefectoYDelegaEnServiciosAutorizados() {
        List<AlertaResponse> alertas = List.of(
                alerta(1L, 10L, "Lúpulo Citra", "g", "500.000", "500.000"),
                alerta(2L, 11L, "Levadura US-05", "unidad", "2.000", "5.000")
        );
        StockGlobalResponse saldos = stockGlobalEjemplo();
        List<KardexMovimientoResponse> movimientos = List.of(
                movimiento(100L, ItemTipoKardex.CERVEZA, "Murken IPA", "L", TipoMovimientoKardex.SALIDA, OrigenMovimientoKardex.VENTA)
        );

        when(alertaService.listarActivas()).thenReturn(alertas);
        when(stockService.obtenerStockGlobal()).thenReturn(saldos);
        when(kardexService.listarRecientes(DashboardService.DEFAULT_LIMITE_OPERACIONES)).thenReturn(movimientos);

        DashboardResponse respuesta = dashboardService.obtenerResumen();

        assertThat(respuesta.totalAlertasActivas()).isEqualTo(2L);
        assertThat(respuesta.alertasActivas()).isEqualTo(alertas);
        assertThat(respuesta.saldos()).isEqualTo(saldos);
        assertThat(respuesta.operacionesRecientes()).isEqualTo(movimientos);

        verify(alertaService).listarActivas();
        verify(stockService).obtenerStockGlobal();
        verify(kardexService).listarRecientes(10);
        verifyNoMoreInteractions(alertaService, stockService, kardexService);
    }

    @Test
    void obtenerResumenConLimiteNullUsaLimitePorDefecto10() {
        when(alertaService.listarActivas()).thenReturn(List.of());
        when(stockService.obtenerStockGlobal()).thenReturn(new StockGlobalResponse(List.of(), List.of(), List.of()));
        when(kardexService.listarRecientes(10)).thenReturn(List.of());

        DashboardResponse respuesta = dashboardService.obtenerResumen(null);

        assertThat(respuesta.totalAlertasActivas()).isZero();
        assertThat(respuesta.alertasActivas()).isEmpty();
        assertThat(respuesta.saldos().insumos()).isEmpty();
        assertThat(respuesta.operacionesRecientes()).isEmpty();

        verify(alertaService).listarActivas();
        verify(stockService).obtenerStockGlobal();
        verify(kardexService).listarRecientes(10);
        verifyNoMoreInteractions(alertaService, stockService, kardexService);
    }

    @Test
    void obtenerResumenAceptaLimitesExtremosValidos1Y50() {
        StockGlobalResponse saldos = stockGlobalEjemplo();
        List<KardexMovimientoResponse> unMovimiento = List.of(
                movimiento(1L, ItemTipoKardex.INSUMO, "Malta Pale", "kg", TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.COMPRA)
        );
        List<KardexMovimientoResponse> cincuentaMovimientos = List.of(
                movimiento(2L, ItemTipoKardex.BARRIL, "Murken IPA (Barril 30 L)", "barril", TipoMovimientoKardex.ENTRADA, OrigenMovimientoKardex.EMBARRILADO)
        );

        when(alertaService.listarActivas()).thenReturn(List.of());
        when(stockService.obtenerStockGlobal()).thenReturn(saldos);
        when(kardexService.listarRecientes(1)).thenReturn(unMovimiento);
        when(kardexService.listarRecientes(50)).thenReturn(cincuentaMovimientos);

        DashboardResponse resumenMin = dashboardService.obtenerResumen(1);
        DashboardResponse resumenMax = dashboardService.obtenerResumen(50);

        assertThat(resumenMin.operacionesRecientes()).isEqualTo(unMovimiento);
        assertThat(resumenMax.operacionesRecientes()).isEqualTo(cincuentaMovimientos);

        verify(kardexService).listarRecientes(1);
        verify(kardexService).listarRecientes(50);
    }

    @Test
    void dashboardServiceDeclaraTransactionalReadOnlyConAislamientoRepeatableRead() {
        Transactional transactional = DashboardService.class.getAnnotation(Transactional.class);
        assertThat(transactional).isNotNull();
        assertThat(transactional.readOnly()).isTrue();
        assertThat(transactional.isolation()).isEqualTo(Isolation.REPEATABLE_READ);
    }

    @Test
    void obtenerResumenConLimiteFueraDeRangoLanzaIllegalArgumentExceptionSinConsultarServicios() {
        for (int limiteInvalido : List.of(0, -5, 51)) {
            assertThatThrownBy(() -> dashboardService.obtenerResumen(limiteInvalido))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("El parámetro 'limiteOperaciones' debe estar entre 1 y 50");
        }

        verifyNoInteractions(alertaService, stockService, kardexService);
    }

    private static AlertaResponse alerta(
            Long id,
            Long insumoId,
            String nombre,
            String unidad,
            String stockActual,
            String stockMinimo
    ) {
        BigDecimal actual = new BigDecimal(stockActual);
        BigDecimal minimo = new BigDecimal(stockMinimo);
        return new AlertaResponse(
                id,
                insumoId,
                nombre,
                unidad,
                true,
                EstadoAlerta.ACTIVA,
                actual,
                minimo,
                actual,
                minimo,
                FECHA_BASE,
                null
        );
    }

    private static StockGlobalResponse stockGlobalEjemplo() {
        return new StockGlobalResponse(
                List.of(new StockInsumoItem(
                        10L, "Malta Pale", "kg", new BigDecimal("25.000"), new BigDecimal("10.000"), true, false, FECHA_BASE
                )),
                List.of(new StockCervezaItem(
                        20L, "Murken IPA", "IPA", new BigDecimal("50.000"), true, FECHA_BASE
                )),
                List.of(new StockBarrilItem(
                        30L, 20L, "Murken IPA", 30, 2, new BigDecimal("60.000"), FECHA_BASE
                ))
        );
    }

    private static KardexMovimientoResponse movimiento(
            Long id,
            ItemTipoKardex itemTipo,
            String itemNombre,
            String unidadMedida,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo
    ) {
        return new KardexMovimientoResponse(
                id,
                FECHA_BASE,
                itemTipo,
                itemTipo == ItemTipoKardex.INSUMO ? 10L : null,
                itemTipo == ItemTipoKardex.CERVEZA ? 20L : null,
                itemTipo == ItemTipoKardex.BARRIL ? 30L : null,
                itemTipo == ItemTipoKardex.BARRIL ? 30 : null,
                itemNombre,
                unidadMedida,
                tipoMovimiento,
                origenTipo,
                1L,
                new BigDecimal("10.000"),
                new BigDecimal("50.000"),
                "Operación de prueba"
        );
    }
}
