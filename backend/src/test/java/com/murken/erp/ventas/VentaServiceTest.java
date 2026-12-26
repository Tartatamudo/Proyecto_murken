package com.murken.erp.ventas;

import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.shared.CurrentActorProvider;
import com.murken.erp.ventas.domain.CervezaInactivaVentaException;
import com.murken.erp.ventas.domain.EstadoVenta;
import com.murken.erp.ventas.domain.PrecioTotalInconsistenteException;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.domain.Venta;
import com.murken.erp.ventas.domain.VentaNotFoundException;
import com.murken.erp.ventas.domain.VentaYaAnuladaException;
import com.murken.erp.ventas.dto.AnularVentaRequest;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.dto.VentaResponse;
import com.murken.erp.ventas.repository.VentaRepository;
import com.murken.erp.ventas.service.VentaService;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private CervezaService cervezaService;

    @Mock
    private BarrilService barrilService;

    @Mock
    private KardexService kardexService;

    @Mock
    private CurrentActorProvider currentActorProvider;

    @InjectMocks
    private VentaService ventaService;

    @Test
    void registrarVentaGranelExitosaDescuentaStockYRegistraKardex() {
        CervezaResponse inicial = cerveza(1L, "Murken IPA", "100.000", true);
        CervezaResponse actualizada = cerveza(1L, "Murken IPA", "75.500", true);

        when(cervezaService.obtenerBloqueada(1L)).thenReturn(inicial);
        when(cervezaService.descontarStockLitros(1L, new BigDecimal("24.500"))).thenReturn(actualizada);
        when(ventaRepository.saveAndFlush(any(Venta.class))).thenAnswer(invocation -> {
            Venta v = invocation.getArgument(0);
            ReflectionTestUtils.setField(v, "id", 10L);
            return v;
        });

        VentaRequest request = new VentaRequest(
                1L,
                TipoVenta.GRANEL,
                new BigDecimal("24.50"),
                null,
                null,
                new BigDecimal("3500.00"),
                new BigDecimal("85750.00"),
                "  Despacho directo  "
        );

        VentaResponse response = ventaService.registrar(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.cervezaId()).isEqualTo(1L);
        assertThat(response.cervezaNombre()).isEqualTo("Murken IPA");
        assertThat(response.tipoVenta()).isEqualTo(TipoVenta.GRANEL);
        assertThat(response.barrilStockId()).isNull();
        assertThat(response.capacidadBarrilLitros()).isNull();
        assertThat(response.cantidadBarriles()).isNull();
        assertThat(response.litros()).isEqualByComparingTo("24.500");
        assertThat(response.precioUnitario()).isEqualByComparingTo("3500.00");
        assertThat(response.precioTotal()).isEqualByComparingTo("85750.00");
        assertThat(response.estado()).isEqualTo(EstadoVenta.ACTIVA);
        assertThat(response.observacion()).isEqualTo("Despacho directo");
        assertThat(response.stockLitrosResultante()).isEqualByComparingTo("75.500");
        assertThat(response.cantidadBarrilesResultante()).isNull();

        verify(barrilService, never()).descontarBarrilesLlenos(any(), any(), anyInt());
        verify(kardexService).registrarSalidaCerveza(
                eq(1L),
                eq(OrigenMovimientoKardex.VENTA),
                eq(10L),
                eq(new BigDecimal("24.500")),
                eq(new BigDecimal("75.500")),
                anyString()
        );
    }

    @Test
    void registrarVentaBarrilExitosaCalculaLitrosAutoritativamenteYRegistraKardexBarril() {
        CervezaResponse ipa = cerveza(2L, "Murken Lager", "50.000", true);
        BarrilStockResponse barrilActualizado = barrilStock(7L, 2L, "Murken Lager", 30, 4);

        when(cervezaService.obtenerBloqueada(2L)).thenReturn(ipa);
        when(barrilService.descontarBarrilesLlenos(2L, CapacidadBarril.L30, 3)).thenReturn(barrilActualizado);
        when(ventaRepository.saveAndFlush(any(Venta.class))).thenAnswer(invocation -> {
            Venta v = invocation.getArgument(0);
            ReflectionTestUtils.setField(v, "id", 15L);
            return v;
        });

        // En modalidad BARRIL se envía litros=null y el servidor calcula autoritativamente 30 * 3 = 90.000
        VentaRequest request = new VentaRequest(
                2L,
                TipoVenta.BARRIL,
                null,
                30,
                3,
                new BigDecimal("90000.00"),
                new BigDecimal("270000.00"),
                "Entrega evento"
        );

        VentaResponse response = ventaService.registrar(request);

        assertThat(response.id()).isEqualTo(15L);
        assertThat(response.tipoVenta()).isEqualTo(TipoVenta.BARRIL);
        assertThat(response.barrilStockId()).isEqualTo(7L);
        assertThat(response.capacidadBarrilLitros()).isEqualTo(30);
        assertThat(response.cantidadBarriles()).isEqualTo(3);
        assertThat(response.litros()).isEqualByComparingTo("90.000");
        assertThat(response.stockLitrosResultante()).isNull();
        assertThat(response.cantidadBarrilesResultante()).isEqualTo(4);

        verify(cervezaService, never()).descontarStockLitros(any(), any());
        verify(kardexService).registrarSalidaBarril(
                eq(7L),
                eq(OrigenMovimientoKardex.VENTA),
                eq(15L),
                eq(BigDecimal.valueOf(3)),
                eq(BigDecimal.valueOf(4)),
                anyString()
        );
    }

    @Test
    void rechazaPorLitrosOBarrilesInsuficientesSinGuardarVentaNiKardex() {
        when(cervezaService.obtenerBloqueada(1L)).thenReturn(cerveza(1L, "Murken IPA", "10.000", true));
        when(cervezaService.descontarStockLitros(1L, new BigDecimal("25.000")))
                .thenThrow(new StockLitrosInsuficienteException(
                        1L, new BigDecimal("10.000"), new BigDecimal("25.000")));

        VentaRequest granelInsuficiente = new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("25.000"), null, null,
                new BigDecimal("3000.00"), new BigDecimal("75000.00"), null
        );

        assertThatThrownBy(() -> ventaService.registrar(granelInsuficiente))
                .isInstanceOf(StockLitrosInsuficienteException.class);

        when(barrilService.descontarBarrilesLlenos(1L, CapacidadBarril.L50, 4))
                .thenThrow(new BarrilesInsuficientesException(1L, CapacidadBarril.L50, 1, 4));

        VentaRequest barrilInsuficiente = new VentaRequest(
                1L, TipoVenta.BARRIL, null, 50, 4,
                new BigDecimal("140000.00"), new BigDecimal("560000.00"), null
        );

        assertThatThrownBy(() -> ventaService.registrar(barrilInsuficiente))
                .isInstanceOf(BarrilesInsuficientesException.class);

        verify(ventaRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaCerveza(any(), any(), any(), any(), any(), any());
        verify(kardexService, never()).registrarSalidaBarril(any(), any(), any(), any(), any(), any());
    }

    @Test
    void anularVentaGranelYBarrilDevuelvenStockYRegistranKardexAnulacionVenta() {
        Venta ventaGranel = Venta.granel(
                1L, new BigDecimal("15.000"), new BigDecimal("3000.00"), new BigDecimal("45000.00"), null
        );
        ReflectionTestUtils.setField(ventaGranel, "id", 20L);

        CervezaResponse restaurada = cerveza(1L, "Murken IPA", "65.000", true);
        when(ventaRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(ventaGranel));
        when(ventaRepository.saveAndFlush(ventaGranel)).thenReturn(ventaGranel);
        when(cervezaService.aumentarStockLitros(1L, new BigDecimal("15.000"))).thenReturn(restaurada);

        VentaResponse anuladaGranel = ventaService.anular(20L, new AnularVentaRequest("  Pedido cancelado  "));

        assertThat(anuladaGranel.estado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(anuladaGranel.motivoAnulacion()).isEqualTo("Pedido cancelado");
        assertThat(anuladaGranel.anuladaEn()).isNotNull();
        assertThat(anuladaGranel.stockLitrosResultante()).isEqualByComparingTo("65.000");

        verify(kardexService).registrarEntradaCerveza(
                eq(1L),
                eq(OrigenMovimientoKardex.ANULACION_VENTA),
                eq(20L),
                eq(new BigDecimal("15.000")),
                eq(new BigDecimal("65.000")),
                anyString()
        );

        Venta ventaBarril = Venta.barril(
                2L, 8L, CapacidadBarril.L20, 2, new BigDecimal("40.000"),
                new BigDecimal("60000.00"), new BigDecimal("120000.00"), null
        );
        ReflectionTestUtils.setField(ventaBarril, "id", 21L);

        BarrilStockResponse barrilRestaurado = barrilStock(8L, 2L, "Murken Stout", 20, 5);
        when(ventaRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(ventaBarril));
        when(ventaRepository.saveAndFlush(ventaBarril)).thenReturn(ventaBarril);
        when(barrilService.devolverBarrilesLlenos(8L, 2)).thenReturn(barrilRestaurado);

        VentaResponse anuladaBarril = ventaService.anular(21L, new AnularVentaRequest("Error en despacho"));

        assertThat(anuladaBarril.estado()).isEqualTo(EstadoVenta.ANULADA);
        assertThat(anuladaBarril.cantidadBarrilesResultante()).isEqualTo(5);
        assertThat(anuladaBarril.cervezaNombre()).isEqualTo("Murken Stout");

        verify(kardexService).registrarEntradaBarril(
                eq(8L),
                eq(OrigenMovimientoKardex.ANULACION_VENTA),
                eq(21L),
                eq(BigDecimal.valueOf(2)),
                eq(BigDecimal.valueOf(5)),
                anyString()
        );
    }

    @Test
    void rechazaVentaYaAnuladaInexistenteCervezaInactivaYValidacionesModalidad() {
        when(ventaRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ventaService.anular(999L, new AnularVentaRequest("No existe")))
                .isInstanceOf(VentaNotFoundException.class);

        Venta yaAnulada = Venta.granel(
                1L, new BigDecimal("10.000"), new BigDecimal("2000.00"), new BigDecimal("20000.00"), null
        );
        ReflectionTestUtils.setField(yaAnulada, "id", 30L);
        yaAnulada.anular("Motivo previo", OffsetDateTime.now(ZoneOffset.UTC));
        when(ventaRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(yaAnulada));

        assertThatThrownBy(() -> ventaService.anular(30L, new AnularVentaRequest("Reintento")))
                .isInstanceOf(VentaYaAnuladaException.class);

        verify(cervezaService, never()).aumentarStockLitros(any(), any());
        verify(barrilService, never()).devolverBarrilesLlenos(any(), anyInt());

        when(cervezaService.obtenerBloqueada(3L)).thenReturn(cerveza(3L, "Inactiva", "100.000", false));
        VentaRequest conCervezaInactiva = new VentaRequest(
                3L, TipoVenta.GRANEL, new BigDecimal("5.000"), null, null,
                new BigDecimal("1000.00"), new BigDecimal("5000.00"), null
        );
        assertThatThrownBy(() -> ventaService.registrar(conCervezaInactiva))
                .isInstanceOf(CervezaInactivaVentaException.class);

        // Modalidad GRANEL sin litros -> 400
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, null, null, null,
                new BigDecimal("1000.00"), new BigDecimal("1000.00"), null
        ))).isInstanceOf(IllegalArgumentException.class);

        // Modalidad GRANEL con campos de barril -> 400
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("10.000"), 30, 1,
                new BigDecimal("1000.00"), new BigDecimal("10000.00"), null
        ))).isInstanceOf(IllegalArgumentException.class);

        // Modalidad BARRIL con capacidad 25 -> 400
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 25, 1,
                new BigDecimal("1000.00"), new BigDecimal("1000.00"), null
        ))).isInstanceOf(IllegalArgumentException.class);

        // Modalidad BARRIL con cantidad 0 -> 400
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 20, 0,
                new BigDecimal("1000.00"), new BigDecimal("1000.00"), null
        ))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registrarVentaValidaPrecioTotalConToleranciaYRedondeoHalfUpEnGranelYBarril() {
        // Rechazos GRANEL
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("15.000"), null, null,
                new BigDecimal("2500.00"), new BigDecimal("1.00"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class)
                .satisfies(ex -> {
                    PrecioTotalInconsistenteException ptie = (PrecioTotalInconsistenteException) ex;
                    assertThat(ptie.getPrecioTotalEsperado()).isEqualByComparingTo("37500.00");
                    assertThat(ptie.getPrecioTotalEnviado()).isEqualByComparingTo("1.00");
                });

        // Límites ±0.02 GRANEL (1.005 * 1.01 = 1.01505 -> HALF_UP = 1.02)
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("1.005"), null, null,
                new BigDecimal("1.01"), new BigDecimal("1.04"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class);
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("1.005"), null, null,
                new BigDecimal("1.01"), new BigDecimal("1.00"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class);

        // Rechazos BARRIL
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 30, 2,
                new BigDecimal("85000.00"), new BigDecimal("100.00"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class)
                .satisfies(ex -> {
                    PrecioTotalInconsistenteException ptie = (PrecioTotalInconsistenteException) ex;
                    assertThat(ptie.getPrecioTotalEsperado()).isEqualByComparingTo("170000.00");
                    assertThat(ptie.getPrecioTotalEnviado()).isEqualByComparingTo("100.00");
                });

        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 30, 2,
                new BigDecimal("85000.00"), new BigDecimal("170000.02"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class);
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 30, 2,
                new BigDecimal("85000.00"), new BigDecimal("169999.98"), null
        ))).isInstanceOf(PrecioTotalInconsistenteException.class);

        verify(cervezaService, never()).obtenerPorId(any());
        verify(cervezaService, never()).descontarStockLitros(any(), any());
        verify(barrilService, never()).descontarBarrilesLlenos(any(), any(), anyInt());
        verify(ventaRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaCerveza(any(), any(), any(), any(), any(), any());
        verify(kardexService, never()).registrarSalidaBarril(any(), any(), any(), any(), any(), any());

        // Aceptación en bordes ±0.01 y HALF_UP
        CervezaResponse cerveza = cerveza(1L, "Murken IPA", "100.000", true);
        when(cervezaService.obtenerBloqueada(1L)).thenReturn(cerveza);
        when(cervezaService.descontarStockLitros(eq(1L), any(BigDecimal.class))).thenReturn(cerveza);
        when(barrilService.descontarBarrilesLlenos(1L, CapacidadBarril.L30, 2))
                .thenReturn(barrilStock(5L, 1L, "Murken IPA", 30, 3));
        when(ventaRepository.saveAndFlush(any(Venta.class))).thenAnswer(invocation -> {
            Venta v = invocation.getArgument(0);
            ReflectionTestUtils.setField(v, "id", 77L);
            return v;
        });

        // GRANEL 1.005 * 1.01 = 1.02; +0.01 = 1.03 y -0.01 = 1.01
        assertThat(ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("1.005"), null, null,
                new BigDecimal("1.01"), new BigDecimal("1.03"), null
        )).precioTotal()).isEqualByComparingTo("1.03");

        assertThat(ventaService.registrar(new VentaRequest(
                1L, TipoVenta.GRANEL, new BigDecimal("1.005"), null, null,
                new BigDecimal("1.01"), new BigDecimal("1.01"), null
        )).precioTotal()).isEqualByComparingTo("1.01");

        // BARRIL 2 * 85000.00 = 170000.00; +0.01 y -0.01
        assertThat(ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 30, 2,
                new BigDecimal("85000.00"), new BigDecimal("170000.01"), null
        )).precioTotal()).isEqualByComparingTo("170000.01");

        assertThat(ventaService.registrar(new VentaRequest(
                1L, TipoVenta.BARRIL, null, 30, 2,
                new BigDecimal("85000.00"), new BigDecimal("169999.99"), null
        )).precioTotal()).isEqualByComparingTo("169999.99");
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarValidaRangoFechasYOrdenDescendente() {
        OffsetDateTime desde = OffsetDateTime.parse("2026-11-20T00:00:00Z");
        OffsetDateTime hasta = OffsetDateTime.parse("2026-11-10T00:00:00Z");

        assertThatThrownBy(() -> ventaService.listar(null, null, null, desde, hasta))
                .isInstanceOf(IllegalArgumentException.class);

        when(ventaRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        assertThat(ventaService.listar(1L, TipoVenta.GRANEL, EstadoVenta.ACTIVA, hasta, desde)).isEmpty();

        ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
        verify(ventaRepository).findAll(any(Specification.class), sortCaptor.capture());
        assertThat(sortCaptor.getValue().getOrderFor("fecha").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sortCaptor.getValue().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    private static CervezaResponse cerveza(Long id, String nombre, String stockLitros, boolean activo) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new CervezaResponse(id, nombre, "Ale", new BigDecimal(stockLitros), activo, ahora, ahora);
    }

    private static BarrilStockResponse barrilStock(
            Long id,
            Long cervezaId,
            String cervezaNombre,
            int capacidadLitros,
            int cantidadLlenos
    ) {
        return new BarrilStockResponse(
                id,
                cervezaId,
                cervezaNombre,
                capacidadLitros,
                cantidadLlenos,
                BigDecimal.valueOf((long) capacidadLitros * cantidadLlenos),
                OffsetDateTime.now(ZoneOffset.UTC)
        );
    }
}
