package com.murken.erp.compras;

import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.compras.domain.Compra;
import com.murken.erp.compras.domain.CompraNotFoundException;
import com.murken.erp.compras.domain.CompraYaAnuladaException;
import com.murken.erp.compras.domain.CostoTotalInconsistenteException;
import com.murken.erp.compras.domain.EstadoCompra;
import com.murken.erp.compras.domain.InsumoInactivoCompraException;
import com.murken.erp.compras.dto.AnularCompraRequest;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.dto.CompraResponse;
import com.murken.erp.compras.repository.CompraRepository;
import com.murken.erp.compras.service.CompraService;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.StockInsuficienteException;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompraServiceTest {

    @Mock
    private CompraRepository compraRepository;

    @Mock
    private InsumoService insumoService;

    @Mock
    private KardexService kardexService;

    @Mock
    private AlertaService alertaService;

    @InjectMocks
    private CompraService compraService;

    @Test
    void registrarCompraExitosaAumentaStockRegistraKardexYEvaluaAlerta() {
        InsumoResponse inicial = insumo(1L, "Malta Pale", UnidadMedida.KG, "5.000", "10.000", true);
        InsumoResponse actualizado = insumo(1L, "Malta Pale", UnidadMedida.KG, "30.500", "10.000", true);

        when(insumoService.obtenerPorId(1L)).thenReturn(inicial);
        when(insumoService.aumentarStock(1L, new BigDecimal("25.5"))).thenReturn(actualizado);
        when(compraRepository.saveAndFlush(any(Compra.class))).thenAnswer(invocation -> {
            Compra entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 10L);
            return entidad;
        });

        CompraRequest request = new CompraRequest(
                1L,
                new BigDecimal("25.5"),
                new BigDecimal("1200.5"),
                new BigDecimal("30612.75"),
                "  Factura proveedor local  "
        );

        CompraResponse respuesta = compraService.registrar(request);

        assertThat(respuesta.id()).isEqualTo(10L);
        assertThat(respuesta.insumoId()).isEqualTo(1L);
        assertThat(respuesta.insumoNombre()).isEqualTo("Malta Pale");
        assertThat(respuesta.unidadMedida()).isEqualTo("kg");
        assertThat(respuesta.cantidad()).isEqualByComparingTo("25.500");
        assertThat(respuesta.cantidad().scale()).isEqualTo(3);
        assertThat(respuesta.costoUnitario()).isEqualByComparingTo("1200.50");
        assertThat(respuesta.costoUnitario().scale()).isEqualTo(2);
        assertThat(respuesta.costoTotal()).isEqualByComparingTo("30612.75");
        assertThat(respuesta.estado()).isEqualTo(EstadoCompra.ACTIVA);
        assertThat(respuesta.observacion()).isEqualTo("Factura proveedor local");
        assertThat(respuesta.stockResultante()).isEqualByComparingTo("30.500");

        verify(insumoService).aumentarStock(1L, new BigDecimal("25.5"));
        verify(kardexService).registrarEntradaInsumo(
                eq(1L),
                eq(OrigenMovimientoKardex.COMPRA),
                eq(10L),
                eq(new BigDecimal("25.500")),
                eq(new BigDecimal("30.500")),
                anyString()
        );
        verify(alertaService).evaluarInsumo(1L);
    }

    @Test
    void registrarCompraConInsumoInexistenteLanzaNotFoundSinEfectosColaterales() {
        when(insumoService.obtenerPorId(999L)).thenThrow(new InsumoNotFoundException(999L));

        CompraRequest request = new CompraRequest(
                999L,
                new BigDecimal("10.000"),
                new BigDecimal("500.00"),
                new BigDecimal("5000.00"),
                null
        );

        assertThatThrownBy(() -> compraService.registrar(request))
                .isInstanceOf(InsumoNotFoundException.class);

        verify(insumoService, never()).aumentarStock(any(), any());
        verify(compraRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarEntradaInsumo(any(), any(), any(), any(), any(), any());
        verify(alertaService, never()).evaluarInsumo(any());
    }

    @Test
    void registrarCompraConInsumoInactivoLanzaConflictoSinEfectosColaterales() {
        InsumoResponse inactivo = insumo(2L, "Lúpulo Antiguo", UnidadMedida.G, "0.000", "50.000", false);
        when(insumoService.obtenerPorId(2L)).thenReturn(inactivo);

        CompraRequest request = new CompraRequest(
                2L,
                new BigDecimal("100.000"),
                new BigDecimal("15.00"),
                new BigDecimal("1500.00"),
                "   "
        );

        assertThatThrownBy(() -> compraService.registrar(request))
                .isInstanceOf(InsumoInactivoCompraException.class);

        verify(insumoService, never()).aumentarStock(any(), any());
        verify(compraRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarEntradaInsumo(any(), any(), any(), any(), any(), any());
        verify(alertaService, never()).evaluarInsumo(any());
    }

    @Test
    void anularCompraExitosaDescuentaStockRegistraKardexYEvaluaAlerta() {
        Compra compra = new Compra(
                1L,
                new BigDecimal("20.000"),
                new BigDecimal("1000.00"),
                new BigDecimal("20000.00"),
                "Ingreso inicial"
        );
        ReflectionTestUtils.setField(compra, "id", 15L);

        InsumoResponse trasDescuento = insumo(1L, "Malta Pale", UnidadMedida.KG, "5.000", "10.000", true);

        when(compraRepository.findByIdForUpdate(15L)).thenReturn(Optional.of(compra));
        when(insumoService.descontarStock(1L, new BigDecimal("20.000"))).thenReturn(trasDescuento);
        when(compraRepository.saveAndFlush(compra)).thenReturn(compra);

        CompraResponse respuesta = compraService.anular(15L, new AnularCompraRequest("  Error de cantidad digitada  "));

        assertThat(respuesta.id()).isEqualTo(15L);
        assertThat(respuesta.estado()).isEqualTo(EstadoCompra.ANULADA);
        assertThat(respuesta.motivoAnulacion()).isEqualTo("Error de cantidad digitada");
        assertThat(respuesta.anuladaEn()).isNotNull();
        assertThat(respuesta.stockResultante()).isEqualByComparingTo("5.000");

        verify(insumoService).descontarStock(1L, new BigDecimal("20.000"));
        verify(kardexService).registrarSalidaInsumo(
                eq(1L),
                eq(OrigenMovimientoKardex.ANULACION_COMPRA),
                eq(15L),
                eq(new BigDecimal("20.000")),
                eq(new BigDecimal("5.000")),
                anyString()
        );
        verify(alertaService).evaluarInsumo(1L);
    }

    @Test
    void anularCompraInexistenteOYaAnuladaRechazaSinMoverStockNiKardex() {
        when(compraRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> compraService.anular(404L, new AnularCompraRequest("No existe")))
                .isInstanceOf(CompraNotFoundException.class);

        Compra yaAnulada = new Compra(
                1L,
                new BigDecimal("10.000"),
                new BigDecimal("500.00"),
                new BigDecimal("5000.00"),
                null
        );
        ReflectionTestUtils.setField(yaAnulada, "id", 20L);
        yaAnulada.anular("Motivo previo", OffsetDateTime.now(ZoneOffset.UTC));

        when(compraRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(yaAnulada));

        assertThatThrownBy(() -> compraService.anular(20L, new AnularCompraRequest("Segundo intento")))
                .isInstanceOf(CompraYaAnuladaException.class);

        verify(insumoService, never()).descontarStock(any(), any());
        verify(compraRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaInsumo(any(), any(), any(), any(), any(), any());
        verify(alertaService, never()).evaluarInsumo(any());
    }

    @Test
    void anularCompraConStockInsuficienteAbortaSinModificarCompraNiRegistrarKardex() {
        Compra compra = new Compra(
                3L,
                new BigDecimal("25.000"),
                new BigDecimal("800.00"),
                new BigDecimal("20000.00"),
                null
        );
        ReflectionTestUtils.setField(compra, "id", 30L);

        when(compraRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(compra));
        when(insumoService.descontarStock(3L, new BigDecimal("25.000")))
                .thenThrow(new StockInsuficienteException(3L, new BigDecimal("10.000"), new BigDecimal("25.000")));

        assertThatThrownBy(() -> compraService.anular(30L, new AnularCompraRequest("Stock consumido")))
                .isInstanceOf(StockInsuficienteException.class);

        assertThat(compra.getEstado()).isEqualTo(EstadoCompra.ACTIVA);
        assertThat(compra.getAnuladaEn()).isNull();
        assertThat(compra.getMotivoAnulacion()).isNull();
        verify(compraRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaInsumo(any(), any(), any(), any(), any(), any());
        verify(alertaService, never()).evaluarInsumo(any());
    }

    @Test
    void registrarCompraValidaCostoTotalConToleranciaYRedondeoHalfUpYRechazaDiscrepancias() {
        CompraRequest discrepanciaMayor = new CompraRequest(
                1L,
                new BigDecimal("10.000"),
                new BigDecimal("1200.00"),
                new BigDecimal("1.00"),
                null
        );
        assertThatThrownBy(() -> compraService.registrar(discrepanciaMayor))
                .isInstanceOf(CostoTotalInconsistenteException.class)
                .satisfies(ex -> {
                    CostoTotalInconsistenteException ctie = (CostoTotalInconsistenteException) ex;
                    assertThat(ctie.getCostoTotalEsperado()).isEqualByComparingTo("12000.00");
                    assertThat(ctie.getCostoTotalEnviado()).isEqualByComparingTo("1.00");
                });

        // Límites ±0.02 rechazados (1.005 * 1.01 = 1.01505 -> HALF_UP = 1.02)
        assertThatThrownBy(() -> compraService.registrar(new CompraRequest(
                1L, new BigDecimal("1.005"), new BigDecimal("1.01"), new BigDecimal("1.04"), null
        ))).isInstanceOf(CostoTotalInconsistenteException.class);
        assertThatThrownBy(() -> compraService.registrar(new CompraRequest(
                1L, new BigDecimal("1.005"), new BigDecimal("1.01"), new BigDecimal("1.00"), null
        ))).isInstanceOf(CostoTotalInconsistenteException.class);

        verify(insumoService, never()).obtenerPorId(any());
        verify(insumoService, never()).aumentarStock(any(), any());
        verify(compraRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarEntradaInsumo(any(), any(), any(), any(), any(), any());
        verify(alertaService, never()).evaluarInsumo(any());

        // Aceptación en bordes ±0.01 y redondeo HALF_UP
        InsumoResponse inicial = insumo(1L, "Malta Pale", UnidadMedida.KG, "0.000", "10.000", true);
        InsumoResponse actualizado = insumo(1L, "Malta Pale", UnidadMedida.KG, "1.005", "10.000", true);
        when(insumoService.obtenerPorId(1L)).thenReturn(inicial);
        when(insumoService.aumentarStock(eq(1L), any(BigDecimal.class))).thenReturn(actualizado);
        when(compraRepository.saveAndFlush(any(Compra.class))).thenAnswer(invocation -> {
            Compra entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 99L);
            return entidad;
        });

        // 1.005 * 1.01 = 1.01505 -> 1.02; +0.01 = 1.03 y -0.01 = 1.01
        CompraResponse masUnCentavo = compraService.registrar(new CompraRequest(
                1L, new BigDecimal("1.005"), new BigDecimal("1.01"), new BigDecimal("1.03"), null
        ));
        assertThat(masUnCentavo.costoTotal()).isEqualByComparingTo("1.03");

        CompraResponse menosUnCentavo = compraService.registrar(new CompraRequest(
                1L, new BigDecimal("1.005"), new BigDecimal("1.01"), new BigDecimal("1.01"), null
        ));
        assertThat(menosUnCentavo.costoTotal()).isEqualByComparingTo("1.01");

        // 0.335 * 10.00 = 3.350 -> 3.35
        CompraResponse halfUpExacto = compraService.registrar(new CompraRequest(
                1L, new BigDecimal("0.335"), new BigDecimal("10.00"), new BigDecimal("3.35"), null
        ));
        assertThat(halfUpExacto.costoTotal()).isEqualByComparingTo("3.35");
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarValidaRangoDeFechasYOrdenaDescendente() {
        OffsetDateTime desde = OffsetDateTime.parse("2026-11-20T00:00:00Z");
        OffsetDateTime hasta = OffsetDateTime.parse("2026-11-10T00:00:00Z");

        assertThatThrownBy(() -> compraService.listar(null, null, desde, hasta))
                .isInstanceOf(IllegalArgumentException.class);

        when(compraRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        assertThat(compraService.listar(1L, EstadoCompra.ACTIVA, hasta, desde)).isEmpty();

        ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
        verify(compraRepository).findAll(any(Specification.class), sortCaptor.capture());
        assertThat(sortCaptor.getValue().getOrderFor("fecha").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sortCaptor.getValue().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
        verify(insumoService, never()).listar(any(), any());
    }

    private static InsumoResponse insumo(
            Long id,
            String nombre,
            UnidadMedida unidadMedida,
            String stockActual,
            String stockMinimo,
            boolean activo
    ) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new InsumoResponse(
                id,
                nombre,
                unidadMedida,
                new BigDecimal(stockActual),
                new BigDecimal(stockMinimo),
                activo,
                new BigDecimal(stockActual).compareTo(new BigDecimal(stockMinimo)) <= 0,
                ahora,
                ahora
        );
    }
}
