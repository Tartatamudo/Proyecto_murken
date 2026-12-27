package com.murken.erp.alertas;

import com.murken.erp.alertas.domain.AlertaStock;
import com.murken.erp.alertas.domain.EstadoAlerta;
import com.murken.erp.alertas.dto.AlertaResponse;
import com.murken.erp.alertas.dto.FiltroEstadoAlerta;
import com.murken.erp.alertas.repository.AlertaRepository;
import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.insumos.domain.InsumoStockModificadoEvent;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertaServiceTest {

    @Mock
    private AlertaRepository alertaRepository;

    @Mock
    private InsumoService insumoService;

    @InjectMocks
    private AlertaService alertaService;

    @Test
    void evaluarInsumoCreaAlertaActivaCuandoStockMenorOIgualAMinimo() {
        InsumoResponse menor = insumo(1L, "Malta Pale", UnidadMedida.KG, "5.000", "10.000", true);
        InsumoResponse igual = insumo(2L, "Lúpulo Citra", UnidadMedida.G, "50.000", "50.000", true);

        when(insumoService.obtenerPorId(1L)).thenReturn(menor);
        when(insumoService.obtenerPorId(2L)).thenReturn(igual);
        when(alertaRepository.findByActivaInsumoId(1L)).thenReturn(Optional.empty());
        when(alertaRepository.findByActivaInsumoId(2L)).thenReturn(Optional.empty());
        when(alertaRepository.saveAndFlush(any(AlertaStock.class))).thenAnswer(inv -> inv.getArgument(0));

        alertaService.evaluarInsumo(1L);
        alertaService.onInsumoStockModificado(new InsumoStockModificadoEvent(2L));

        ArgumentCaptor<AlertaStock> captor = ArgumentCaptor.forClass(AlertaStock.class);
        verify(alertaRepository, times(2)).saveAndFlush(captor.capture());

        AlertaStock alertaMenor = captor.getAllValues().get(0);
        assertThat(alertaMenor.getInsumoId()).isEqualTo(1L);
        assertThat(alertaMenor.getEstado()).isEqualTo(EstadoAlerta.ACTIVA);
        assertThat(alertaMenor.getActivaInsumoId()).isEqualTo(1L);
        assertThat(alertaMenor.getStockActualMomento()).isEqualByComparingTo("5.000");
        assertThat(alertaMenor.getStockMinimoMomento()).isEqualByComparingTo("10.000");
        assertThat(alertaMenor.getCreadaEn()).isNotNull();
        assertThat(alertaMenor.getResueltaEn()).isNull();

        AlertaStock alertaIgual = captor.getAllValues().get(1);
        assertThat(alertaIgual.getInsumoId()).isEqualTo(2L);
        assertThat(alertaIgual.getEstado()).isEqualTo(EstadoAlerta.ACTIVA);
        assertThat(alertaIgual.getActivaInsumoId()).isEqualTo(2L);
        assertThat(alertaIgual.getStockActualMomento()).isEqualByComparingTo("50.000");
        assertThat(alertaIgual.getStockMinimoMomento()).isEqualByComparingTo("50.000");
    }

    @Test
    void reevaluarInsumoEnAlertaEsIdempotenteYActualizaValoresDelMomento() {
        AlertaStock existente = AlertaStock.crearActiva(1L, new BigDecimal("8.000"), new BigDecimal("10.000"));
        ReflectionTestUtils.setField(existente, "id", 15L);

        when(insumoService.obtenerPorId(1L))
                .thenReturn(insumo(1L, "Malta Pale", UnidadMedida.KG, "3.500", "20.000", true));
        when(alertaRepository.findByActivaInsumoId(1L)).thenReturn(Optional.of(existente));

        alertaService.evaluarInsumo(1L);

        verify(alertaRepository).saveAndFlush(existente);
        assertThat(existente.getId()).isEqualTo(15L);
        assertThat(existente.getEstado()).isEqualTo(EstadoAlerta.ACTIVA);
        assertThat(existente.getActivaInsumoId()).isEqualTo(1L);
        assertThat(existente.getStockActualMomento()).isEqualByComparingTo("3.500");
        assertThat(existente.getStockMinimoMomento()).isEqualByComparingTo("20.000");
        assertThat(existente.getResueltaEn()).isNull();
    }

    @Test
    void evaluarInsumoResuelveAlertaCuandoSuperaMinimoYReactivaCreandoNuevaFila() {
        AlertaStock activaInicial = AlertaStock.crearActiva(1L, new BigDecimal("0.000"), new BigDecimal("10.000"));
        ReflectionTestUtils.setField(activaInicial, "id", 10L);

        when(insumoService.obtenerPorId(1L))
                .thenReturn(insumo(1L, "Malta Pale", UnidadMedida.KG, "15.000", "10.000", true))
                .thenReturn(insumo(1L, "Malta Pale", UnidadMedida.KG, "15.000", "10.000", true))
                .thenReturn(insumo(1L, "Malta Pale", UnidadMedida.KG, "9.000", "10.000", true));

        when(alertaRepository.findByActivaInsumoId(1L))
                .thenReturn(Optional.of(activaInicial))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());
        when(alertaRepository.saveAndFlush(any(AlertaStock.class))).thenAnswer(inv -> inv.getArgument(0));

        alertaService.evaluarInsumo(1L);

        assertThat(activaInicial.getEstado()).isEqualTo(EstadoAlerta.RESUELTA);
        assertThat(activaInicial.getActivaInsumoId()).isNull();
        assertThat(activaInicial.getResueltaEn()).isNotNull();
        assertThat(activaInicial.getStockActualMomento()).isEqualByComparingTo("0.000");
        assertThat(activaInicial.getStockMinimoMomento()).isEqualByComparingTo("10.000");

        // Segunda evaluación sin alerta activa no debe persistir nada
        alertaService.evaluarInsumo(1L);
        verify(alertaRepository, times(1)).saveAndFlush(any());

        // Al volver a caer <= mínimo crea una nueva fila ACTIVA conservando la RESUELTA previa
        alertaService.evaluarInsumo(1L);

        ArgumentCaptor<AlertaStock> captor = ArgumentCaptor.forClass(AlertaStock.class);
        verify(alertaRepository, times(2)).saveAndFlush(captor.capture());

        AlertaStock reactivada = captor.getAllValues().get(1);
        assertThat(reactivada).isNotSameAs(activaInicial);
        assertThat(reactivada.getEstado()).isEqualTo(EstadoAlerta.ACTIVA);
        assertThat(reactivada.getActivaInsumoId()).isEqualTo(1L);
        assertThat(reactivada.getStockActualMomento()).isEqualByComparingTo("9.000");
        assertThat(reactivada.getResueltaEn()).isNull();
    }

    @Test
    void listarPorEstadoYContarActivasProyectanDatosDeInsumo() {
        AlertaStock activa = AlertaStock.crearActiva(1L, new BigDecimal("2.000"), new BigDecimal("10.000"));
        ReflectionTestUtils.setField(activa, "id", 20L);

        AlertaStock resuelta = AlertaStock.crearActiva(2L, new BigDecimal("1.000"), new BigDecimal("5.000"));
        ReflectionTestUtils.setField(resuelta, "id", 19L);
        resuelta.resolver(new BigDecimal("12.000"), new BigDecimal("5.000"), OffsetDateTime.now(ZoneOffset.UTC));

        InsumoResponse insumo1 = insumo(1L, "Malta Pale", UnidadMedida.KG, "2.000", "10.000", true);
        InsumoResponse insumo2 = insumo(2L, "Levadura US-05", UnidadMedida.UNIDAD, "12.000", "5.000", false);

        when(alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.ACTIVA)).thenReturn(List.of(activa));
        when(alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.RESUELTA)).thenReturn(List.of(resuelta));
        when(alertaRepository.findAllByOrderByCreadaEnDescIdDesc()).thenReturn(List.of(activa, resuelta));
        when(alertaRepository.countByEstado(EstadoAlerta.ACTIVA)).thenReturn(1L);
        when(insumoService.obtenerPorIds(Set.of(1L))).thenReturn(Map.of(1L, insumo1));
        when(insumoService.obtenerPorIds(Set.of(2L))).thenReturn(Map.of(2L, insumo2));
        when(insumoService.obtenerPorIds(Set.of(1L, 2L))).thenReturn(Map.of(1L, insumo1, 2L, insumo2));

        List<AlertaResponse> activas = alertaService.listarActivas();
        assertThat(activas).hasSize(1);
        assertThat(activas.get(0).id()).isEqualTo(20L);
        assertThat(activas.get(0).insumoNombre()).isEqualTo("Malta Pale");
        assertThat(activas.get(0).unidadMedida()).isEqualTo("kg");
        assertThat(activas.get(0).insumoActivo()).isTrue();
        assertThat(activas.get(0).estado()).isEqualTo(EstadoAlerta.ACTIVA);

        List<AlertaResponse> resueltas = alertaService.listarPorEstado(FiltroEstadoAlerta.RESUELTA);
        assertThat(resueltas).hasSize(1);
        assertThat(resueltas.get(0).id()).isEqualTo(19L);
        assertThat(resueltas.get(0).insumoNombre()).isEqualTo("Levadura US-05");
        assertThat(resueltas.get(0).unidadMedida()).isEqualTo("unidad");
        assertThat(resueltas.get(0).insumoActivo()).isFalse();
        assertThat(resueltas.get(0).estado()).isEqualTo(EstadoAlerta.RESUELTA);
        assertThat(resueltas.get(0).resueltaEn()).isNotNull();

        List<AlertaResponse> todas = alertaService.listarPorEstado(FiltroEstadoAlerta.TODAS);
        assertThat(todas).hasSize(2);
        assertThat(todas).extracting(AlertaResponse::id).containsExactly(20L, 19L);

        assertThat(alertaService.contarActivas()).isEqualTo(1L);
    }

    @Test
    void listarPorEstadoVacioNoConsultaInsumos() {
        when(alertaRepository.findByEstadoOrderByCreadaEnDescIdDesc(EstadoAlerta.ACTIVA)).thenReturn(List.of());

        assertThat(alertaService.listarPorEstado(FiltroEstadoAlerta.ACTIVA)).isEmpty();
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
