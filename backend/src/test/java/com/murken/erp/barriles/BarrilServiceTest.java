package com.murken.erp.barriles;

import com.murken.erp.barriles.domain.BarrilStock;
import com.murken.erp.barriles.domain.BarrilStockNotFoundException;
import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.CervezaInactivaBarrilException;
import com.murken.erp.barriles.domain.Embarrilado;
import com.murken.erp.barriles.domain.EmbarriladoNotFoundException;
import com.murken.erp.barriles.domain.EmbarriladoYaAnuladoException;
import com.murken.erp.barriles.domain.EstadoEmbarrilado;
import com.murken.erp.barriles.dto.AnularEmbarriladoRequest;
import com.murken.erp.barriles.dto.BarrilStockResponse;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.repository.BarrilStockRepository;
import com.murken.erp.barriles.repository.EmbarriladoRepository;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BarrilServiceTest {

    @Mock
    private BarrilStockRepository barrilStockRepository;

    @Mock
    private EmbarriladoRepository embarriladoRepository;

    @Mock
    private CervezaService cervezaService;

    @Mock
    private KardexService kardexService;

    @InjectMocks
    private BarrilService barrilService;

    @Test
    void embarrilarExitosoCreaBarrilStockPerezosamenteDescuentaGranelYRegistraDosMovimientosKardex() {
        CervezaResponse inicial = cerveza(1L, "Murken IPA", "100.000", true);
        CervezaResponse actualizada = cerveza(1L, "Murken IPA", "10.000", true);

        when(cervezaService.obtenerBloqueada(1L)).thenReturn(inicial);
        when(cervezaService.descontarStockLitros(1L, new BigDecimal("90.000"))).thenReturn(actualizada);
        when(barrilStockRepository.findByCervezaIdAndCapacidadLitrosForUpdate(1L, CapacidadBarril.L30))
                .thenReturn(Optional.empty());
        when(barrilStockRepository.saveAndFlush(any(BarrilStock.class))).thenAnswer(invocation -> {
            BarrilStock stock = invocation.getArgument(0);
            if (stock.getId() == null) {
                ReflectionTestUtils.setField(stock, "id", 5L);
            }
            return stock;
        });
        when(embarriladoRepository.saveAndFlush(any(Embarrilado.class))).thenAnswer(invocation -> {
            Embarrilado emb = invocation.getArgument(0);
            ReflectionTestUtils.setField(emb, "id", 12L);
            return emb;
        });

        EmbarrilarRequest request = new EmbarrilarRequest(1L, CapacidadBarril.L30, 3, "  Lote tarde  ");
        EmbarriladoResponse response = barrilService.embarrilar(request);

        assertThat(response.id()).isEqualTo(12L);
        assertThat(response.cervezaId()).isEqualTo(1L);
        assertThat(response.cervezaNombre()).isEqualTo("Murken IPA");
        assertThat(response.barrilStockId()).isEqualTo(5L);
        assertThat(response.capacidadLitros()).isEqualTo(30);
        assertThat(response.cantidadBarriles()).isEqualTo(3);
        assertThat(response.litrosTotales()).isEqualByComparingTo("90.000");
        assertThat(response.estado()).isEqualTo(EstadoEmbarrilado.ACTIVO);
        assertThat(response.observacion()).isEqualTo("Lote tarde");
        assertThat(response.stockCervezaResultante()).isEqualByComparingTo("10.000");
        assertThat(response.cantidadBarrilesResultante()).isEqualTo(3);

        verify(barrilStockRepository, times(2)).saveAndFlush(any(BarrilStock.class));
        verify(kardexService).registrarSalidaCerveza(
                eq(1L),
                eq(OrigenMovimientoKardex.EMBARRILADO),
                eq(12L),
                eq(new BigDecimal("90.000")),
                eq(new BigDecimal("10.000")),
                anyString()
        );
        verify(kardexService).registrarEntradaBarril(
                eq(5L),
                eq(OrigenMovimientoKardex.EMBARRILADO),
                eq(12L),
                eq(BigDecimal.valueOf(3)),
                eq(BigDecimal.valueOf(3)),
                anyString()
        );
    }

    @Test
    void embarrilarConLitrosInsuficientesRechazaSinCrearBarrilStockNiKardex() {
        CervezaResponse inicial = cerveza(1L, "Murken IPA", "50.000", true);
        when(cervezaService.obtenerBloqueada(1L)).thenReturn(inicial);
        when(cervezaService.descontarStockLitros(1L, new BigDecimal("100.000")))
                .thenThrow(new StockLitrosInsuficienteException(
                        1L, new BigDecimal("50.000"), new BigDecimal("100.000")));

        EmbarrilarRequest request = new EmbarrilarRequest(1L, CapacidadBarril.L50, 2, null);

        assertThatThrownBy(() -> barrilService.embarrilar(request))
                .isInstanceOf(StockLitrosInsuficienteException.class);

        verify(barrilStockRepository, never()).findByCervezaIdAndCapacidadLitrosForUpdate(any(), any());
        verify(barrilStockRepository, never()).saveAndFlush(any());
        verify(embarriladoRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaCerveza(any(), any(), any(), any(), any(), any());
        verify(kardexService, never()).registrarEntradaBarril(any(), any(), any(), any(), any(), any());
    }

    @Test
    void embarrilarConCervezaInactivaLanzaConflictoSinMoverNada() {
        CervezaResponse inactiva = cerveza(2L, "Stout Antigua", "80.000", false);
        when(cervezaService.obtenerBloqueada(2L)).thenReturn(inactiva);

        EmbarrilarRequest request = new EmbarrilarRequest(2L, CapacidadBarril.L20, 2, null);

        assertThatThrownBy(() -> barrilService.embarrilar(request))
                .isInstanceOf(CervezaInactivaBarrilException.class);

        verify(cervezaService, never()).descontarStockLitros(any(), any());
        verify(barrilStockRepository, never()).saveAndFlush(any());
        verify(embarriladoRepository, never()).saveAndFlush(any());
    }

    @Test
    void anularEmbarriladoExitosoDescuentaBarrilesRestauraGranelYRegistraKardexInverso() {
        BarrilStock barrilStock = new BarrilStock(1L, CapacidadBarril.L20);
        ReflectionTestUtils.setField(barrilStock, "id", 7L);
        barrilStock.sumarLlenos(5);

        Embarrilado embarrilado = new Embarrilado(
                1L, 7L, CapacidadBarril.L20, 3, new BigDecimal("60.000"), "Carga inicial"
        );
        ReflectionTestUtils.setField(embarrilado, "id", 21L);

        CervezaResponse bloqueada = cerveza(1L, "Murken Blonde", "20.000", true);
        CervezaResponse restaurada = cerveza(1L, "Murken Blonde", "80.000", true);

        when(embarriladoRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(embarrilado));
        when(cervezaService.obtenerBloqueada(1L)).thenReturn(bloqueada);
        when(barrilStockRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(barrilStock));
        when(barrilStockRepository.saveAndFlush(barrilStock)).thenReturn(barrilStock);
        when(cervezaService.aumentarStockLitros(1L, new BigDecimal("60.000"))).thenReturn(restaurada);
        when(embarriladoRepository.saveAndFlush(embarrilado)).thenReturn(embarrilado);

        EmbarriladoResponse response = barrilService.anularEmbarrilado(
                21L,
                new AnularEmbarriladoRequest("  Error en capacidad registrada  ")
        );

        assertThat(response.id()).isEqualTo(21L);
        assertThat(response.estado()).isEqualTo(EstadoEmbarrilado.ANULADO);
        assertThat(response.motivoAnulacion()).isEqualTo("Error en capacidad registrada");
        assertThat(response.anuladoEn()).isNotNull();
        assertThat(response.stockCervezaResultante()).isEqualByComparingTo("80.000");
        assertThat(response.cantidadBarrilesResultante()).isEqualTo(2);
        assertThat(barrilStock.getCantidadLlenos()).isEqualTo(2);

        verify(kardexService).registrarSalidaBarril(
                eq(7L),
                eq(OrigenMovimientoKardex.ANULACION_EMBARRILADO),
                eq(21L),
                eq(BigDecimal.valueOf(3)),
                eq(BigDecimal.valueOf(2)),
                anyString()
        );
        verify(kardexService).registrarEntradaCerveza(
                eq(1L),
                eq(OrigenMovimientoKardex.ANULACION_EMBARRILADO),
                eq(21L),
                eq(new BigDecimal("60.000")),
                eq(new BigDecimal("80.000")),
                anyString()
        );
    }

    @Test
    void anularEmbarriladoConBarrilesInsuficientesLanza409SinModificarStockNiKardex() {
        BarrilStock barrilStock = new BarrilStock(1L, CapacidadBarril.L30);
        ReflectionTestUtils.setField(barrilStock, "id", 8L);
        barrilStock.sumarLlenos(1);

        Embarrilado embarrilado = new Embarrilado(
                1L, 8L, CapacidadBarril.L30, 3, new BigDecimal("90.000"), null
        );
        ReflectionTestUtils.setField(embarrilado, "id", 22L);

        when(embarriladoRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(embarrilado));
        when(cervezaService.obtenerBloqueada(1L)).thenReturn(cerveza(1L, "Murken IPA", "10.000", true));
        when(barrilStockRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(barrilStock));

        assertThatThrownBy(() -> barrilService.anularEmbarrilado(22L, new AnularEmbarriladoRequest("Ya vendidos")))
                .isInstanceOf(BarrilesInsuficientesException.class)
                .satisfies(ex -> {
                    BarrilesInsuficientesException bie = (BarrilesInsuficientesException) ex;
                    assertThat(bie.getCervezaId()).isEqualTo(1L);
                    assertThat(bie.getCapacidadLitros()).isEqualTo(CapacidadBarril.L30);
                    assertThat(bie.getDisponibles()).isEqualTo(1);
                    assertThat(bie.getSolicitados()).isEqualTo(3);
                });

        assertThat(barrilStock.getCantidadLlenos()).isEqualTo(1);
        assertThat(embarrilado.getEstado()).isEqualTo(EstadoEmbarrilado.ACTIVO);
        verify(barrilStockRepository, never()).saveAndFlush(any());
        verify(cervezaService, never()).aumentarStockLitros(any(), any());
        verify(embarriladoRepository, never()).saveAndFlush(any());
        verify(kardexService, never()).registrarSalidaBarril(any(), any(), any(), any(), any(), any());
        verify(kardexService, never()).registrarEntradaCerveza(any(), any(), any(), any(), any(), any());
    }

    @Test
    void anularEmbarriladoInexistenteOYaAnuladoRechazaSinEfectosColaterales() {
        when(embarriladoRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> barrilService.anularEmbarrilado(404L, new AnularEmbarriladoRequest("No existe")))
                .isInstanceOf(EmbarriladoNotFoundException.class);

        Embarrilado yaAnulado = new Embarrilado(
                1L, 8L, CapacidadBarril.L20, 2, new BigDecimal("40.000"), null
        );
        ReflectionTestUtils.setField(yaAnulado, "id", 30L);
        yaAnulado.anular("Motivo previo", OffsetDateTime.now(ZoneOffset.UTC));

        when(embarriladoRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(yaAnulado));

        assertThatThrownBy(() -> barrilService.anularEmbarrilado(30L, new AnularEmbarriladoRequest("Reintento")))
                .isInstanceOf(EmbarriladoYaAnuladoException.class);

        verify(barrilStockRepository, never()).findByIdForUpdate(any());
        verify(cervezaService, never()).aumentarStockLitros(any(), any());
        verify(kardexService, never()).registrarSalidaBarril(any(), any(), any(), any(), any(), any());
    }

    @Test
    void descontarYDevolverBarrilesLlenosParaVentasValidanSaldosYActualizanStock() {
        BarrilStock stock = new BarrilStock(3L, CapacidadBarril.L50);
        ReflectionTestUtils.setField(stock, "id", 9L);
        stock.sumarLlenos(4);

        when(barrilStockRepository.findByCervezaIdAndCapacidadLitrosForUpdate(3L, CapacidadBarril.L50))
                .thenReturn(Optional.of(stock));
        when(barrilStockRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(stock));
        when(barrilStockRepository.saveAndFlush(stock)).thenReturn(stock);
        when(cervezaService.obtenerPorId(3L)).thenReturn(cerveza(3L, "Murken Amber", "12.000", true));

        BarrilStockResponse trasDescuento = barrilService.descontarBarrilesLlenos(3L, CapacidadBarril.L50, 2);
        assertThat(trasDescuento.cantidadLlenos()).isEqualTo(2);
        assertThat(trasDescuento.litrosEquivalentes()).isEqualByComparingTo("100.000");

        BarrilStockResponse trasDevolucionPorId = barrilService.devolverBarrilesLlenos(9L, 1);
        assertThat(trasDevolucionPorId.cantidadLlenos()).isEqualTo(3);

        BarrilStockResponse trasDevolucionPorCapacidad = barrilService.devolverBarrilesLlenos(3L, CapacidadBarril.L50, 2);
        assertThat(trasDevolucionPorCapacidad.cantidadLlenos()).isEqualTo(5);

        assertThatThrownBy(() -> barrilService.descontarBarrilesLlenos(3L, CapacidadBarril.L50, 10))
                .isInstanceOf(BarrilesInsuficientesException.class);

        when(barrilStockRepository.findByCervezaIdAndCapacidadLitrosForUpdate(99L, CapacidadBarril.L20))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> barrilService.descontarBarrilesLlenos(99L, CapacidadBarril.L20, 1))
                .isInstanceOf(BarrilesInsuficientesException.class);

        when(barrilStockRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> barrilService.devolverBarrilesLlenos(999L, 1))
                .isInstanceOf(BarrilStockNotFoundException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listarValidaFechasYOrdenamiento() {
        OffsetDateTime desde = OffsetDateTime.parse("2026-11-20T00:00:00Z");
        OffsetDateTime hasta = OffsetDateTime.parse("2026-11-10T00:00:00Z");

        assertThatThrownBy(() -> barrilService.listarEmbarrilados(null, null, desde, hasta))
                .isInstanceOf(IllegalArgumentException.class);

        when(embarriladoRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        assertThat(barrilService.listarEmbarrilados(1L, EstadoEmbarrilado.ACTIVO, hasta, desde)).isEmpty();

        ArgumentCaptor<Sort> embarriladosSort = ArgumentCaptor.forClass(Sort.class);
        verify(embarriladoRepository).findAll(any(Specification.class), embarriladosSort.capture());
        assertThat(embarriladosSort.getValue().getOrderFor("fecha").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(embarriladosSort.getValue().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);

        when(barrilStockRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        assertThat(barrilService.listarStock(1L, CapacidadBarril.L30)).isEmpty();

        ArgumentCaptor<Sort> stockSort = ArgumentCaptor.forClass(Sort.class);
        verify(barrilStockRepository).findAll(any(Specification.class), stockSort.capture());
        assertThat(stockSort.getValue().getOrderFor("cervezaId").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(stockSort.getValue().getOrderFor("capacidadLitros").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    private static CervezaResponse cerveza(Long id, String nombre, String stockLitros, boolean activo) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new CervezaResponse(id, nombre, "Ale", new BigDecimal(stockLitros), activo, ahora, ahora);
    }
}
