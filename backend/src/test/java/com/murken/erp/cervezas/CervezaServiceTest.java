package com.murken.erp.cervezas;

import com.murken.erp.cervezas.domain.Cerveza;
import com.murken.erp.cervezas.domain.CervezaDuplicadaException;
import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.repository.CervezaRepository;
import com.murken.erp.cervezas.service.CervezaService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CervezaServiceTest {

    @Mock
    private CervezaRepository cervezaRepository;

    @InjectMocks
    private CervezaService cervezaService;

    @Test
    void crearCervezaNaceConStockCeroActivoYNormalizaNombreYEstilo() {
        CervezaRequest request = new CervezaRequest("  Murken IPA  ", "  India Pale Ale  ");
        when(cervezaRepository.existsByNombreIgnoreCase("Murken IPA")).thenReturn(false);
        when(cervezaRepository.saveAndFlush(any(Cerveza.class))).thenAnswer(invocation -> {
            Cerveza entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 1L);
            return entidad;
        });

        CervezaResponse respuesta = cervezaService.crear(request);

        assertThat(respuesta.id()).isEqualTo(1L);
        assertThat(respuesta.nombre()).isEqualTo("Murken IPA");
        assertThat(respuesta.estilo()).isEqualTo("India Pale Ale");
        assertThat(respuesta.stockLitros()).isEqualByComparingTo("0.000");
        assertThat(respuesta.stockLitros().scale()).isEqualTo(3);
        assertThat(respuesta.activo()).isTrue();

        CervezaRequest sinEstilo = new CervezaRequest("  Murken Lager  ", "   ");
        when(cervezaRepository.existsByNombreIgnoreCase("Murken Lager")).thenReturn(false);

        CervezaResponse respuestaSinEstilo = cervezaService.crear(sinEstilo);
        assertThat(respuestaSinEstilo.nombre()).isEqualTo("Murken Lager");
        assertThat(respuestaSinEstilo.estilo()).isNull();
        assertThat(respuestaSinEstilo.stockLitros()).isEqualByComparingTo("0.000");
    }

    @Test
    void crearCervezaRechazaNombreDuplicado() {
        CervezaRequest request = new CervezaRequest("Murken Amber", "Amber Ale");
        when(cervezaRepository.existsByNombreIgnoreCase("Murken Amber")).thenReturn(true);

        assertThatThrownBy(() -> cervezaService.crear(request))
                .isInstanceOf(CervezaDuplicadaException.class);

        verify(cervezaRepository, never()).saveAndFlush(any());
    }

    @Test
    void actualizarCervezaConservaStockLitrosIntactoYRechazaDuplicado() {
        Cerveza existente = new Cerveza("Murken Stout", "Dry Stout");
        ReflectionTestUtils.setField(existente, "id", 7L);
        existente.aumentarStockLitros(new BigDecimal("120.500"));

        when(cervezaRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existente));
        when(cervezaRepository.existsByNombreIgnoreCaseAndIdNot("Murken Imperial Stout", 7L)).thenReturn(false);
        when(cervezaRepository.saveAndFlush(existente)).thenReturn(existente);

        CervezaResponse actualizada = cervezaService.actualizar(
                7L,
                new CervezaRequest("  Murken Imperial Stout  ", "   ")
        );

        assertThat(actualizada.nombre()).isEqualTo("Murken Imperial Stout");
        assertThat(actualizada.estilo()).isNull();
        assertThat(actualizada.stockLitros()).isEqualByComparingTo("120.500");
        verify(cervezaRepository).findByIdForUpdate(7L);
        verify(cervezaRepository, never()).findById(any());

        when(cervezaRepository.existsByNombreIgnoreCaseAndIdNot("Murken Blonde", 7L)).thenReturn(true);
        assertThatThrownBy(() -> cervezaService.actualizar(
                7L,
                new CervezaRequest("Murken Blonde", "Blonde Ale")
        )).isInstanceOf(CervezaDuplicadaException.class);
    }

    @Test
    void cambiarEstadoUsaBloqueoPesimistaYConservaStockLitrosIntacto() {
        Cerveza existente = new Cerveza("Murken Amber", "Amber Ale");
        ReflectionTestUtils.setField(existente, "id", 8L);
        existente.aumentarStockLitros(new BigDecimal("75.250"));

        when(cervezaRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(existente));
        when(cervezaRepository.saveAndFlush(existente)).thenReturn(existente);

        CervezaResponse desactivada = cervezaService.cambiarEstado(8L, false);

        assertThat(desactivada.activo()).isFalse();
        assertThat(desactivada.stockLitros()).isEqualByComparingTo("75.250");
        verify(cervezaRepository).findByIdForUpdate(8L);
        verify(cervezaRepository, never()).findById(any());
    }

    @Test
    void obtenerBloqueadaUsaBloqueoPesimistaYRechazaInexistente() {
        Cerveza cerveza = new Cerveza("Murken Bock", "Bock");
        ReflectionTestUtils.setField(cerveza, "id", 5L);
        when(cervezaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(cerveza));

        CervezaResponse respuesta = cervezaService.obtenerBloqueada(5L);
        assertThat(respuesta.id()).isEqualTo(5L);
        assertThat(respuesta.nombre()).isEqualTo("Murken Bock");
        verify(cervezaRepository).findByIdForUpdate(5L);

        when(cervezaRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cervezaService.obtenerBloqueada(999L))
                .isInstanceOf(CervezaNotFoundException.class);
    }

    @Test
    void aumentarYDescontarStockLitrosUsanBloqueoPesimistaYEscalaTres() {
        Cerveza cerveza = new Cerveza("Murken Pale", "Pale Ale");
        ReflectionTestUtils.setField(cerveza, "id", 3L);

        when(cervezaRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(cerveza));
        when(cervezaRepository.saveAndFlush(cerveza)).thenReturn(cerveza);

        CervezaResponse trasAumento = cervezaService.aumentarStockLitros(3L, new BigDecimal("250.1256"));
        assertThat(trasAumento.stockLitros()).isEqualByComparingTo("250.126");
        assertThat(trasAumento.stockLitros().scale()).isEqualTo(3);

        CervezaResponse trasDescuento = cervezaService.descontarStockLitros(3L, new BigDecimal("50.126"));
        assertThat(trasDescuento.stockLitros()).isEqualByComparingTo("200.000");
        assertThat(trasDescuento.stockLitros().scale()).isEqualTo(3);
    }

    @Test
    void descontarStockLitrosConSaldoInsuficienteLanzaExcepcionSinModificarSaldo() {
        Cerveza cerveza = new Cerveza("Murken Porter", "Porter");
        ReflectionTestUtils.setField(cerveza, "id", 9L);
        cerveza.aumentarStockLitros(new BigDecimal("40.000"));

        when(cervezaRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(cerveza));

        assertThatThrownBy(() -> cervezaService.descontarStockLitros(9L, new BigDecimal("60.000")))
                .isInstanceOf(StockLitrosInsuficienteException.class)
                .satisfies(ex -> {
                    StockLitrosInsuficienteException sie = (StockLitrosInsuficienteException) ex;
                    assertThat(sie.getCervezaId()).isEqualTo(9L);
                    assertThat(sie.getStockLitros()).isEqualByComparingTo("40.000");
                    assertThat(sie.getLitrosSolicitados()).isEqualByComparingTo("60.000");
                });

        assertThat(cerveza.getStockLitros()).isEqualByComparingTo("40.000");
        verify(cervezaRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaLitrosNoPositivosYCervezaInexistente() {
        assertThatThrownBy(() -> cervezaService.aumentarStockLitros(1L, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.aumentarStockLitros(1L, new BigDecimal("-5.000")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.aumentarStockLitros(1L, new BigDecimal("0.0001")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.aumentarStockLitros(1L, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> cervezaService.descontarStockLitros(1L, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.descontarStockLitros(1L, new BigDecimal("-0.500")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.descontarStockLitros(1L, new BigDecimal("0.0001")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cervezaService.descontarStockLitros(1L, null))
                .isInstanceOf(IllegalArgumentException.class);

        verify(cervezaRepository, never()).findByIdForUpdate(any());

        when(cervezaRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cervezaService.aumentarStockLitros(999L, BigDecimal.TEN))
                .isInstanceOf(CervezaNotFoundException.class);
        assertThatThrownBy(() -> cervezaService.descontarStockLitros(999L, BigDecimal.TEN))
                .isInstanceOf(CervezaNotFoundException.class);
    }
}
