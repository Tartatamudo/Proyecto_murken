package com.murken.erp.insumos;

import com.murken.erp.insumos.domain.Insumo;
import com.murken.erp.insumos.domain.InsumoDuplicadoException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.InsumoStockModificadoEvent;
import com.murken.erp.insumos.domain.StockInsuficienteException;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.repository.InsumoRepository;
import com.murken.erp.insumos.service.InsumoService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsumoServiceTest {

    @Mock
    private InsumoRepository insumoRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private InsumoService insumoService;

    @Test
    void crearInsumoNaceConSaldoCeroActivoYPublicaEvento() {
        InsumoRequest request = new InsumoRequest("  Malta Pale  ", UnidadMedida.KG, new BigDecimal("10.5"));
        when(insumoRepository.existsByNombreIgnoreCase("Malta Pale")).thenReturn(false);
        when(insumoRepository.saveAndFlush(any(Insumo.class))).thenAnswer(invocation -> {
            Insumo entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 1L);
            return entidad;
        });

        InsumoResponse respuesta = insumoService.crear(request);

        assertThat(respuesta.id()).isEqualTo(1L);
        assertThat(respuesta.nombre()).isEqualTo("Malta Pale");
        assertThat(respuesta.unidadMedida()).isEqualTo(UnidadMedida.KG);
        assertThat(respuesta.stockActual()).isEqualByComparingTo("0.000");
        assertThat(respuesta.stockActual().scale()).isEqualTo(3);
        assertThat(respuesta.stockMinimo()).isEqualByComparingTo("10.500");
        assertThat(respuesta.activo()).isTrue();
        assertThat(respuesta.enAlerta()).isTrue();

        ArgumentCaptor<InsumoStockModificadoEvent> eventCaptor = ArgumentCaptor.forClass(InsumoStockModificadoEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue()).isEqualTo(
                new InsumoStockModificadoEvent(1L, new BigDecimal("0.000"), new BigDecimal("10.500"))
        );
    }

    @Test
    void crearInsumoRechazaNombreDuplicado() {
        InsumoRequest request = new InsumoRequest("Lúpulo Cascade", UnidadMedida.G, new BigDecimal("100"));
        when(insumoRepository.existsByNombreIgnoreCase("Lúpulo Cascade")).thenReturn(true);

        assertThatThrownBy(() -> insumoService.crear(request))
                .isInstanceOf(InsumoDuplicadoException.class);

        verify(insumoRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void actualizarInsumoConservaStockActualIntactoYRechazaDuplicado() {
        Insumo existente = new Insumo("Malta Pilsen", UnidadMedida.KG, new BigDecimal("5.000"));
        ReflectionTestUtils.setField(existente, "id", 7L);
        existente.aumentarStock(new BigDecimal("25.000"));

        when(insumoRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existente));
        when(insumoRepository.existsByNombreIgnoreCaseAndIdNot("Malta Pilsen Premium", 7L)).thenReturn(false);
        when(insumoRepository.saveAndFlush(existente)).thenReturn(existente);

        InsumoResponse actualizado = insumoService.actualizar(
                7L,
                new InsumoRequest("Malta Pilsen Premium", UnidadMedida.KG, new BigDecimal("30.000"))
        );

        assertThat(actualizado.nombre()).isEqualTo("Malta Pilsen Premium");
        assertThat(actualizado.stockActual()).isEqualByComparingTo("25.000");
        assertThat(actualizado.stockMinimo()).isEqualByComparingTo("30.000");
        assertThat(actualizado.enAlerta()).isTrue();
        verify(insumoRepository).findByIdForUpdate(7L);
        verify(insumoRepository, never()).findById(any());
        verify(eventPublisher).publishEvent(
                new InsumoStockModificadoEvent(7L, new BigDecimal("25.000"), new BigDecimal("30.000"))
        );

        when(insumoRepository.existsByNombreIgnoreCaseAndIdNot("Malta Munich", 7L)).thenReturn(true);
        assertThatThrownBy(() -> insumoService.actualizar(
                7L,
                new InsumoRequest("Malta Munich", UnidadMedida.KG, new BigDecimal("10.000"))
        )).isInstanceOf(InsumoDuplicadoException.class);
    }

    @Test
    void cambiarEstadoUsaBloqueoPesimistaYConservaStockActualIntacto() {
        Insumo existente = new Insumo("Lúpulo Citra", UnidadMedida.G, new BigDecimal("50.000"));
        ReflectionTestUtils.setField(existente, "id", 8L);
        existente.aumentarStock(new BigDecimal("125.000"));

        when(insumoRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(existente));
        when(insumoRepository.saveAndFlush(existente)).thenReturn(existente);

        InsumoResponse desactivado = insumoService.cambiarEstado(8L, false);

        assertThat(desactivado.activo()).isFalse();
        assertThat(desactivado.stockActual()).isEqualByComparingTo("125.000");
        verify(insumoRepository).findByIdForUpdate(8L);
        verify(insumoRepository, never()).findById(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void aumentarYDescontarStockUsanBloqueoPesimistaYPublicanEventos() {
        Insumo insumo = new Insumo("Levadura Ale", UnidadMedida.G, new BigDecimal("50.000"));
        ReflectionTestUtils.setField(insumo, "id", 3L);

        when(insumoRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(insumo));
        when(insumoRepository.saveAndFlush(insumo)).thenReturn(insumo);

        InsumoResponse trasAumento = insumoService.aumentarStock(3L, new BigDecimal("100.125"));
        assertThat(trasAumento.stockActual()).isEqualByComparingTo("100.125");
        assertThat(trasAumento.enAlerta()).isFalse();

        InsumoResponse trasDescuento = insumoService.descontarStock(3L, new BigDecimal("40.000"));
        assertThat(trasDescuento.stockActual()).isEqualByComparingTo("60.125");
        assertThat(trasDescuento.enAlerta()).isFalse();

        verify(eventPublisher).publishEvent(
                new InsumoStockModificadoEvent(3L, new BigDecimal("100.125"), new BigDecimal("50.000"))
        );
        verify(eventPublisher).publishEvent(
                new InsumoStockModificadoEvent(3L, new BigDecimal("60.125"), new BigDecimal("50.000"))
        );
    }

    @Test
    void descontarStockConSaldoInsuficienteLanzaExcepcionSinModificarSaldo() {
        Insumo insumo = new Insumo("Azúcar Candi", UnidadMedida.KG, new BigDecimal("2.000"));
        ReflectionTestUtils.setField(insumo, "id", 9L);
        insumo.aumentarStock(new BigDecimal("3.000"));

        when(insumoRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(insumo));

        assertThatThrownBy(() -> insumoService.descontarStock(9L, new BigDecimal("5.000")))
                .isInstanceOf(StockInsuficienteException.class)
                .satisfies(ex -> {
                    StockInsuficienteException sie = (StockInsuficienteException) ex;
                    assertThat(sie.getInsumoId()).isEqualTo(9L);
                    assertThat(sie.getStockActual()).isEqualByComparingTo("3.000");
                    assertThat(sie.getCantidadSolicitada()).isEqualByComparingTo("5.000");
                });

        assertThat(insumo.getStockActual()).isEqualByComparingTo("3.000");
        verify(insumoRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void rechazaCantidadesNoPositivasEInsumoInexistente() {
        assertThatThrownBy(() -> insumoService.aumentarStock(1L, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> insumoService.aumentarStock(1L, new BigDecimal("-1.000")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> insumoService.aumentarStock(1L, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> insumoService.descontarStock(1L, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> insumoService.descontarStock(1L, new BigDecimal("-0.500")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> insumoService.descontarStock(1L, null))
                .isInstanceOf(IllegalArgumentException.class);

        verify(insumoRepository, never()).findByIdForUpdate(any());

        when(insumoRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> insumoService.aumentarStock(999L, BigDecimal.ONE))
                .isInstanceOf(InsumoNotFoundException.class);
    }
}
