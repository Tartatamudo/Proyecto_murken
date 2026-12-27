package com.murken.erp.produccion;

import com.murken.erp.shared.CurrentActorProvider;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.kardex.service.KardexService;
import com.murken.erp.produccion.domain.CervezaInactivaProduccionException;
import com.murken.erp.produccion.domain.InsumosInsuficientesException;
import com.murken.erp.produccion.domain.Produccion;
import com.murken.erp.produccion.domain.ProduccionNotFoundException;
import com.murken.erp.produccion.domain.RecetaInactivaProduccionException;
import com.murken.erp.produccion.dto.FaltanteInsumoDto;
import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.dto.PrevisualizacionProduccionResponse;
import com.murken.erp.produccion.dto.ProduccionResponse;
import com.murken.erp.produccion.repository.ProduccionRepository;
import com.murken.erp.produccion.service.ProduccionService;
import com.murken.erp.recetas.domain.RecetaNotFoundException;
import com.murken.erp.recetas.dto.RecetaInsumoProduccionDto;
import com.murken.erp.recetas.dto.RecetaProduccionDto;
import com.murken.erp.recetas.service.RecetaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProduccionServiceTest {

    @Mock
    private ProduccionRepository produccionRepository;

    @Mock
    private RecetaService recetaService;

    @Mock
    private InsumoService insumoService;

    @Mock
    private CervezaService cervezaService;

    @Mock
    private KardexService kardexService;

    @Mock
    private CurrentActorProvider currentActorProvider;

    @InjectMocks
    private ProduccionService produccionService;

    @Test
    void prepararExitosaBloqueaEnOrdenAscendenteDescuentaInsumosSumaLitrosRegistraKardexYEvaluaAlertas() {
        // Ingredientes desordenados en el DTO para verificar orden ascendente por insumoId
        RecetaProduccionDto receta = new RecetaProduccionDto(
                5L,
                "IPA Austral",
                2L,
                "American IPA",
                new BigDecimal("100.000"),
                true,
                List.of(
                        new RecetaInsumoProduccionDto(30L, "Levadura US-05", "unidad", new BigDecimal("2.000")),
                        new RecetaInsumoProduccionDto(10L, "Malta Pale", "kg", new BigDecimal("25.000")),
                        new RecetaInsumoProduccionDto(20L, "Lúpulo Citra", "g", new BigDecimal("150.000"))
                )
        );

        CervezaResponse cervezaBloqueada = cerveza(2L, "American IPA", "50.000", true);
        CervezaResponse cervezaActualizada = cerveza(2L, "American IPA", "150.000", true);

        InsumoResponse insumo10 = insumo(10L, "Malta Pale", UnidadMedida.KG, "40.000", "10.000", true);
        InsumoResponse insumo20 = insumo(20L, "Lúpulo Citra", UnidadMedida.G, "200.000", "50.000", true);
        InsumoResponse insumo30 = insumo(30L, "Levadura US-05", UnidadMedida.UNIDAD, "5.000", "2.000", true);

        InsumoResponse insumo10Desc = insumo(10L, "Malta Pale", UnidadMedida.KG, "15.000", "10.000", true);
        InsumoResponse insumo20Desc = insumo(20L, "Lúpulo Citra", UnidadMedida.G, "50.000", "50.000", true);
        InsumoResponse insumo30Desc = insumo(30L, "Levadura US-05", UnidadMedida.UNIDAD, "3.000", "2.000", true);

        when(recetaService.obtenerRecetaParaProduccionBloqueada(5L)).thenReturn(receta);
        when(cervezaService.obtenerBloqueada(2L)).thenReturn(cervezaBloqueada);
        when(insumoService.obtenerBloqueado(10L)).thenReturn(insumo10);
        when(insumoService.obtenerBloqueado(20L)).thenReturn(insumo20);
        when(insumoService.obtenerBloqueado(30L)).thenReturn(insumo30);

        when(produccionRepository.saveAndFlush(any(Produccion.class))).thenAnswer(invocation -> {
            Produccion entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 77L);
            return entidad;
        });

        when(insumoService.descontarStock(10L, new BigDecimal("25.000"))).thenReturn(insumo10Desc);
        when(insumoService.descontarStock(20L, new BigDecimal("150.000"))).thenReturn(insumo20Desc);
        when(insumoService.descontarStock(30L, new BigDecimal("2.000"))).thenReturn(insumo30Desc);
        when(cervezaService.aumentarStockLitros(2L, new BigDecimal("100.000"))).thenReturn(cervezaActualizada);

        ProduccionResponse respuesta = produccionService.preparar(
                new PrepararProduccionRequest(5L, "  Cocción lote mañana  ")
        );

        assertThat(respuesta.id()).isEqualTo(77L);
        assertThat(respuesta.recetaId()).isEqualTo(5L);
        assertThat(respuesta.recetaNombre()).isEqualTo("IPA Austral");
        assertThat(respuesta.cervezaId()).isEqualTo(2L);
        assertThat(respuesta.cervezaNombre()).isEqualTo("American IPA");
        assertThat(respuesta.litrosProducidos()).isEqualByComparingTo("100.000");
        assertThat(respuesta.stockCervezaResultante()).isEqualByComparingTo("150.000");
        assertThat(respuesta.observacion()).isEqualTo("Cocción lote mañana");
        assertThat(respuesta.fecha()).isNotNull();
        assertThat(respuesta.createdAt()).isNotNull();
        assertThat(respuesta.insumos()).hasSize(3);
        assertThat(respuesta.insumos().get(0).insumoId()).isEqualTo(10L);
        assertThat(respuesta.insumos().get(0).cantidadConsumida()).isEqualByComparingTo("25.000");
        assertThat(respuesta.insumos().get(1).insumoId()).isEqualTo(20L);
        assertThat(respuesta.insumos().get(2).insumoId()).isEqualTo(30L);

        InOrder orden = inOrder(
                recetaService,
                cervezaService,
                insumoService,
                produccionRepository,
                kardexService
        );
        orden.verify(recetaService).obtenerRecetaParaProduccionBloqueada(5L);
        orden.verify(cervezaService).obtenerBloqueada(2L);
        orden.verify(insumoService).obtenerBloqueado(10L);
        orden.verify(insumoService).obtenerBloqueado(20L);
        orden.verify(insumoService).obtenerBloqueado(30L);
        orden.verify(produccionRepository).saveAndFlush(any(Produccion.class));

        orden.verify(insumoService).descontarStock(10L, new BigDecimal("25.000"));
        orden.verify(kardexService).registrarSalidaInsumo(
                eq(10L), eq(OrigenMovimientoKardex.PRODUCCION), eq(77L),
                eq(new BigDecimal("25.000")), eq(new BigDecimal("15.000")), anyString()
        );

        orden.verify(insumoService).descontarStock(20L, new BigDecimal("150.000"));
        orden.verify(kardexService).registrarSalidaInsumo(
                eq(20L), eq(OrigenMovimientoKardex.PRODUCCION), eq(77L),
                eq(new BigDecimal("150.000")), eq(new BigDecimal("50.000")), anyString()
        );

        orden.verify(insumoService).descontarStock(30L, new BigDecimal("2.000"));
        orden.verify(kardexService).registrarSalidaInsumo(
                eq(30L), eq(OrigenMovimientoKardex.PRODUCCION), eq(77L),
                eq(new BigDecimal("2.000")), eq(new BigDecimal("3.000")), anyString()
        );

        orden.verify(cervezaService).aumentarStockLitros(2L, new BigDecimal("100.000"));
        orden.verify(kardexService).registrarEntradaCerveza(
                eq(2L), eq(OrigenMovimientoKardex.PRODUCCION), eq(77L),
                eq(new BigDecimal("100.000")), eq(new BigDecimal("150.000")), anyString()
        );
    }

    @Test
    void prepararConMultiplesInsumosFaltantesAbortaSinMutarStockNiKardex() {
        RecetaProduccionDto receta = new RecetaProduccionDto(
                5L,
                "IPA Austral",
                2L,
                "American IPA",
                new BigDecimal("100.000"),
                true,
                List.of(
                        new RecetaInsumoProduccionDto(30L, "Levadura US-05", "unidad", new BigDecimal("4.000")),
                        new RecetaInsumoProduccionDto(10L, "Malta Pale", "kg", new BigDecimal("25.000")),
                        new RecetaInsumoProduccionDto(20L, "Lúpulo Citra", "g", new BigDecimal("150.000"))
                )
        );

        when(recetaService.obtenerRecetaParaProduccionBloqueada(5L)).thenReturn(receta);
        when(cervezaService.obtenerBloqueada(2L)).thenReturn(cerveza(2L, "American IPA", "0.000", true));
        // 10L insuficiente, 20L suficiente, 30L insuficiente
        when(insumoService.obtenerBloqueado(10L))
                .thenReturn(insumo(10L, "Malta Pale", UnidadMedida.KG, "10.000", "5.000", true));
        when(insumoService.obtenerBloqueado(20L))
                .thenReturn(insumo(20L, "Lúpulo Citra", UnidadMedida.G, "300.000", "50.000", true));
        when(insumoService.obtenerBloqueado(30L))
                .thenReturn(insumo(30L, "Levadura US-05", UnidadMedida.UNIDAD, "1.500", "1.000", true));

        assertThatThrownBy(() -> produccionService.preparar(new PrepararProduccionRequest(5L, null)))
                .isInstanceOf(InsumosInsuficientesException.class)
                .satisfies(ex -> {
                    InsumosInsuficientesException err = (InsumosInsuficientesException) ex;
                    assertThat(err.getRecetaId()).isEqualTo(5L);
                    assertThat(err.getRecetaNombre()).isEqualTo("IPA Austral");
                    assertThat(err.getFaltantes()).containsExactly(
                            new FaltanteInsumoDto(
                                    10L, "Malta Pale", "kg",
                                    new BigDecimal("25.000"), new BigDecimal("10.000"), new BigDecimal("15.000")
                            ),
                            new FaltanteInsumoDto(
                                    30L, "Levadura US-05", "unidad",
                                    new BigDecimal("4.000"), new BigDecimal("1.500"), new BigDecimal("2.500")
                            )
                    );
                });

        verify(produccionRepository, never()).saveAndFlush(any());
        verify(produccionRepository, never()).save(any());
        verify(insumoService, never()).descontarStock(any(), any());
        verify(cervezaService, never()).aumentarStockLitros(any(), any());
        verifyNoInteractions(kardexService);
    }

    @Test
    void prepararRechazaRecetaInactivaCervezaInactivaORecetaInexistenteSinMoverStock() {
        when(recetaService.obtenerRecetaParaProduccionBloqueada(999L)).thenThrow(new RecetaNotFoundException(999L));
        assertThatThrownBy(() -> produccionService.preparar(new PrepararProduccionRequest(999L, null)))
                .isInstanceOf(RecetaNotFoundException.class);

        RecetaProduccionDto recetaInactiva = new RecetaProduccionDto(
                6L, "Receta Vieja", 2L, "Amber", new BigDecimal("50.000"), false,
                List.of(new RecetaInsumoProduccionDto(10L, "Malta", "kg", new BigDecimal("10.000")))
        );
        when(recetaService.obtenerRecetaParaProduccionBloqueada(6L)).thenReturn(recetaInactiva);
        assertThatThrownBy(() -> produccionService.preparar(new PrepararProduccionRequest(6L, null)))
                .isInstanceOf(RecetaInactivaProduccionException.class);

        RecetaProduccionDto recetaActiva = new RecetaProduccionDto(
                7L, "Receta Activa", 3L, "Stout", new BigDecimal("50.000"), true,
                List.of(new RecetaInsumoProduccionDto(10L, "Malta", "kg", new BigDecimal("10.000")))
        );
        when(recetaService.obtenerRecetaParaProduccionBloqueada(7L)).thenReturn(recetaActiva);
        when(cervezaService.obtenerBloqueada(3L)).thenReturn(cerveza(3L, "Stout", "0.000", false));
        assertThatThrownBy(() -> produccionService.preparar(new PrepararProduccionRequest(7L, null)))
                .isInstanceOf(CervezaInactivaProduccionException.class);

        verify(insumoService, never()).obtenerBloqueado(any());
        verify(insumoService, never()).descontarStock(any(), any());
        verify(cervezaService, never()).aumentarStockLitros(any(), any());
        verifyNoInteractions(produccionRepository, kardexService);
    }

    @Test
    void previsualizarConYSinFaltantesNoBloqueaNiMutaStock() {
        RecetaProduccionDto receta = new RecetaProduccionDto(
                5L,
                "IPA Austral",
                2L,
                "American IPA",
                new BigDecimal("100.000"),
                true,
                List.of(
                        new RecetaInsumoProduccionDto(20L, "Lúpulo Citra", "g", new BigDecimal("150.000")),
                        new RecetaInsumoProduccionDto(10L, "Malta Pale", "kg", new BigDecimal("25.000"))
                )
        );
        when(recetaService.obtenerRecetaParaProduccion(5L)).thenReturn(receta);
        when(cervezaService.obtenerPorId(2L)).thenReturn(cerveza(2L, "American IPA", "0.000", true));
        when(insumoService.obtenerPorIds(any()))
                .thenReturn(Map.of(
                        10L, insumo(10L, "Malta Pale", UnidadMedida.KG, "10.000", "5.000", true),
                        20L, insumo(20L, "Lúpulo Citra", UnidadMedida.G, "200.000", "50.000", true)
                ));

        PrevisualizacionProduccionResponse conFaltantes = produccionService.previsualizar(5L);
        assertThat(conFaltantes.puedePreparar()).isFalse();
        assertThat(conFaltantes.insumos()).hasSize(2);
        assertThat(conFaltantes.insumos().get(0).suficiente()).isFalse();
        assertThat(conFaltantes.insumos().get(0).faltante()).isEqualByComparingTo("15.000");
        assertThat(conFaltantes.insumos().get(1).suficiente()).isTrue();
        assertThat(conFaltantes.insumos().get(1).faltante()).isEqualByComparingTo("0.000");
        assertThat(conFaltantes.faltantes()).containsExactly(
                new FaltanteInsumoDto(
                        10L, "Malta Pale", "kg",
                        new BigDecimal("25.000"), new BigDecimal("10.000"), new BigDecimal("15.000")
                )
        );

        when(insumoService.obtenerPorIds(any()))
                .thenReturn(Map.of(
                        10L, insumo(10L, "Malta Pale", UnidadMedida.KG, "30.000", "5.000", true),
                        20L, insumo(20L, "Lúpulo Citra", UnidadMedida.G, "200.000", "50.000", true)
                ));
        PrevisualizacionProduccionResponse sinFaltantes = produccionService.previsualizar(5L);
        assertThat(sinFaltantes.puedePreparar()).isTrue();
        assertThat(sinFaltantes.faltantes()).isEmpty();

        verify(insumoService, never()).obtenerPorId(any());

        verify(insumoService, never()).obtenerBloqueado(any());
        verify(insumoService, never()).descontarStock(any(), any());
        verify(cervezaService, never()).obtenerBloqueada(any());
        verifyNoInteractions(produccionRepository, kardexService);
    }

    @Test
    void listarValidaRangoDeFechasYObtenerPorIdInexistenteLanzaNotFound() {
        OffsetDateTime desde = OffsetDateTime.parse("2026-11-20T00:00:00Z");
        OffsetDateTime hasta = OffsetDateTime.parse("2026-11-10T00:00:00Z");

        assertThatThrownBy(() -> produccionService.listar(null, null, desde, hasta))
                .isInstanceOf(IllegalArgumentException.class);

        when(produccionRepository.findWithInsumosById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> produccionService.obtenerPorId(404L))
                .isInstanceOf(ProduccionNotFoundException.class);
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
                ahora,
                ahora
        );
    }

    private static CervezaResponse cerveza(Long id, String nombre, String stockLitros, boolean activo) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new CervezaResponse(
                id,
                nombre,
                "Ale",
                new BigDecimal(stockLitros),
                activo,
                ahora,
                ahora
        );
    }
}
