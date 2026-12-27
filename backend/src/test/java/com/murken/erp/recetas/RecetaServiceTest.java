package com.murken.erp.recetas;

import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.recetas.domain.Receta;
import com.murken.erp.recetas.domain.RecetaDuplicadaException;
import com.murken.erp.recetas.domain.RecetaInsumo;
import com.murken.erp.recetas.domain.RecetaNotFoundException;
import com.murken.erp.recetas.dto.RecetaInsumoProduccionDto;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaProduccionDto;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.repository.RecetaRepository;
import com.murken.erp.recetas.service.RecetaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
class RecetaServiceTest {

    @Mock
    private RecetaRepository recetaRepository;

    @Mock
    private CervezaService cervezaService;

    @Mock
    private InsumoService insumoService;

    @InjectMocks
    private RecetaService recetaService;

    private CervezaResponse cerveza(Long id, String nombre) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new CervezaResponse(id, nombre, "Ale", BigDecimal.ZERO, true, ahora, ahora);
    }

    private InsumoResponse insumo(Long id, String nombre, UnidadMedida unidad) {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        return new InsumoResponse(id, nombre, unidad, BigDecimal.ZERO, BigDecimal.TEN, true, true, ahora, ahora);
    }

    @Test
    void crearRecetaValidaPersistiendoConEscalaTresYProyectandoNombres() {
        RecetaRequest request = new RecetaRequest(
                "  Receta IPA Clásica  ",
                10L,
                new BigDecimal("100.1256"),
                List.of(
                        new RecetaInsumoRequest(2L, new BigDecimal("25.5")),
                        new RecetaInsumoRequest(1L, new BigDecimal("150.25"))
                )
        );

        when(recetaRepository.existsByNombreIgnoreCase("Receta IPA Clásica")).thenReturn(false);
        when(cervezaService.obtenerPorId(10L)).thenReturn(cerveza(10L, "Murken IPA"));
        when(insumoService.obtenerPorId(1L)).thenReturn(insumo(1L, "Lúpulo Cascade", UnidadMedida.G));
        when(insumoService.obtenerPorId(2L)).thenReturn(insumo(2L, "Malta Pale", UnidadMedida.KG));
        when(recetaRepository.saveAndFlush(any(Receta.class))).thenAnswer(invocation -> {
            Receta entidad = invocation.getArgument(0);
            ReflectionTestUtils.setField(entidad, "id", 5L);
            return entidad;
        });

        RecetaResponse respuesta = recetaService.crear(request);

        assertThat(respuesta.id()).isEqualTo(5L);
        assertThat(respuesta.nombre()).isEqualTo("Receta IPA Clásica");
        assertThat(respuesta.cervezaId()).isEqualTo(10L);
        assertThat(respuesta.cervezaNombre()).isEqualTo("Murken IPA");
        assertThat(respuesta.litrosRendimiento()).isEqualByComparingTo("100.126");
        assertThat(respuesta.litrosRendimiento().scale()).isEqualTo(3);
        assertThat(respuesta.activa()).isTrue();
        assertThat(respuesta.insumos()).hasSize(2);
    }

    @Test
    void actualizarRecetaReconciliaIngredientesSinClear() {
        Receta existente = new Receta(
                "Receta Inicial",
                10L,
                new BigDecimal("100.000"),
                Map.of(
                        1L, new BigDecimal("10.000"),
                        2L, new BigDecimal("5.000")
                )
        );
        ReflectionTestUtils.setField(existente, "id", 7L);
        RecetaInsumo lineaRetenida = existente.getInsumos().stream()
                .filter(ri -> ri.getInsumoId().equals(1L))
                .findFirst()
                .orElseThrow();
        ReflectionTestUtils.setField(lineaRetenida, "id", 101L);

        RecetaRequest request = new RecetaRequest(
                "  Receta Actualizada  ",
                11L,
                new BigDecimal("120.000"),
                List.of(
                        new RecetaInsumoRequest(1L, new BigDecimal("12.500")),
                        new RecetaInsumoRequest(3L, new BigDecimal("2.000"))
                )
        );

        when(recetaRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existente));
        when(recetaRepository.existsByNombreIgnoreCaseAndIdNot("Receta Actualizada", 7L)).thenReturn(false);
        when(cervezaService.obtenerPorId(11L)).thenReturn(cerveza(11L, "Murken Amber"));
        when(insumoService.obtenerPorId(1L)).thenReturn(insumo(1L, "Malta Pale", UnidadMedida.KG));
        when(insumoService.obtenerPorId(3L)).thenReturn(insumo(3L, "Levadura", UnidadMedida.UNIDAD));
        when(recetaRepository.saveAndFlush(existente)).thenReturn(existente);

        RecetaResponse actualizada = recetaService.actualizar(7L, request);

        assertThat(actualizada.nombre()).isEqualTo("Receta Actualizada");
        assertThat(actualizada.cervezaId()).isEqualTo(11L);
        assertThat(actualizada.cervezaNombre()).isEqualTo("Murken Amber");
        assertThat(actualizada.litrosRendimiento()).isEqualByComparingTo("120.000");

        // La línea retenida (insumoId=1) conserva su misma instancia/id y actualiza su cantidad
        assertThat(existente.getInsumos()).hasSize(2);
        RecetaInsumo insumo1 = existente.getInsumos().stream()
                .filter(ri -> ri.getInsumoId().equals(1L))
                .findFirst()
                .orElseThrow();
        assertThat(insumo1).isSameAs(lineaRetenida);
        assertThat(insumo1.getCantidad()).isEqualByComparingTo("12.500");

        // El insumoId=2 fue removido y el insumoId=3 fue agregado
        assertThat(existente.getInsumos())
                .extracting(RecetaInsumo::getInsumoId)
                .containsExactlyInAnyOrder(1L, 3L);
    }

    @Test
    void rechazaListaVaciaInsumoDuplicadoNombreDuplicadoYCervezaOInsumoInexistente() {
        RecetaRequest listaVacia = new RecetaRequest("Receta Vacía", 10L, new BigDecimal("50.000"), List.of());
        assertThatThrownBy(() -> recetaService.crear(listaVacia))
                .isInstanceOf(IllegalArgumentException.class);

        RecetaRequest insumoDuplicado = new RecetaRequest(
                "Receta Repetida",
                10L,
                new BigDecimal("50.000"),
                List.of(
                        new RecetaInsumoRequest(1L, new BigDecimal("5.000")),
                        new RecetaInsumoRequest(1L, new BigDecimal("3.000"))
                )
        );
        assertThatThrownBy(() -> recetaService.crear(insumoDuplicado))
                .isInstanceOf(IllegalArgumentException.class);

        RecetaRequest nombreDuplicado = new RecetaRequest(
                "Receta Existente",
                10L,
                new BigDecimal("50.000"),
                List.of(new RecetaInsumoRequest(1L, new BigDecimal("5.000")))
        );
        when(recetaRepository.existsByNombreIgnoreCase("Receta Existente")).thenReturn(true);
        assertThatThrownBy(() -> recetaService.crear(nombreDuplicado))
                .isInstanceOf(RecetaDuplicadaException.class);

        RecetaRequest cervezaInexistente = new RecetaRequest(
                "Receta Nueva",
                999L,
                new BigDecimal("50.000"),
                List.of(new RecetaInsumoRequest(1L, new BigDecimal("5.000")))
        );
        when(recetaRepository.existsByNombreIgnoreCase("Receta Nueva")).thenReturn(false);
        when(cervezaService.obtenerPorId(999L)).thenThrow(new CervezaNotFoundException(999L));
        assertThatThrownBy(() -> recetaService.crear(cervezaInexistente))
                .isInstanceOf(CervezaNotFoundException.class);

        RecetaRequest insumoInexistente = new RecetaRequest(
                "Receta Con Insumo Malo",
                10L,
                new BigDecimal("50.000"),
                List.of(new RecetaInsumoRequest(888L, new BigDecimal("5.000")))
        );
        when(recetaRepository.existsByNombreIgnoreCase("Receta Con Insumo Malo")).thenReturn(false);
        when(cervezaService.obtenerPorId(10L)).thenReturn(cerveza(10L, "Murken IPA"));
        when(insumoService.obtenerPorId(888L)).thenThrow(new InsumoNotFoundException(888L));
        assertThatThrownBy(() -> recetaService.crear(insumoInexistente))
                .isInstanceOf(InsumoNotFoundException.class);

        verify(recetaRepository, never()).saveAndFlush(any());
    }

    @Test
    void obtenerRecetaParaProduccionDevuelveDtoInmutableOrdenadoPorInsumoId() {
        Receta receta = new Receta(
                "Receta Porter",
                12L,
                new BigDecimal("150.000"),
                Map.of(
                        30L, new BigDecimal("2.000"),
                        10L, new BigDecimal("25.000"),
                        20L, new BigDecimal("120.000")
                )
        );
        ReflectionTestUtils.setField(receta, "id", 4L);

        when(recetaRepository.findWithInsumosById(4L)).thenReturn(Optional.of(receta));
        when(cervezaService.obtenerPorId(12L)).thenReturn(cerveza(12L, "Murken Porter"));
        when(insumoService.obtenerPorIds(any())).thenReturn(Map.of(
                10L, insumo(10L, "Malta Base", UnidadMedida.KG),
                20L, insumo(20L, "Lúpulo Fuggle", UnidadMedida.G),
                30L, insumo(30L, "Levadura Ale", UnidadMedida.UNIDAD)
        ));

        RecetaProduccionDto dto = recetaService.obtenerRecetaParaProduccion(4L);

        assertThat(dto.recetaId()).isEqualTo(4L);
        assertThat(dto.recetaNombre()).isEqualTo("Receta Porter");
        assertThat(dto.cervezaId()).isEqualTo(12L);
        assertThat(dto.cervezaNombre()).isEqualTo("Murken Porter");
        assertThat(dto.litrosRendimiento()).isEqualByComparingTo("150.000");
        assertThat(dto.activa()).isTrue();
        assertThat(dto.insumos())
                .extracting(RecetaInsumoProduccionDto::insumoId)
                .containsExactly(10L, 20L, 30L);

        assertThatThrownBy(() -> dto.insumos().add(
                new RecetaInsumoProduccionDto(99L, "X", "kg", BigDecimal.ONE)
        )).isInstanceOf(UnsupportedOperationException.class);

        when(recetaRepository.findWithInsumosById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> recetaService.obtenerRecetaParaProduccion(999L))
                .isInstanceOf(RecetaNotFoundException.class);
    }

    @Test
    void listarFiltraPorQCaseInsensitiveYCambiarEstadoActualizaActiva() {
        Receta r1 = new Receta("IPA Tropical", 10L, new BigDecimal("100.000"), Map.of(1L, BigDecimal.TEN));
        ReflectionTestUtils.setField(r1, "id", 1L);
        Receta r2 = new Receta("Stout Oscura", 11L, new BigDecimal("80.000"), Map.of(1L, BigDecimal.TEN));
        ReflectionTestUtils.setField(r2, "id", 2L);

        when(recetaRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc("ipa")).thenReturn(List.of(r1));
        when(cervezaService.obtenerPorIds(any())).thenReturn(Map.of(
                10L, cerveza(10L, "Murken IPA")
        ));
        when(insumoService.obtenerPorIds(any())).thenReturn(Map.of(
                1L, insumo(1L, "Malta Pale", UnidadMedida.KG)
        ));

        List<RecetaResponse> filtradas = recetaService.listar(null, null, "  ipa ");
        assertThat(filtradas).hasSize(1);
        assertThat(filtradas.get(0).nombre()).isEqualTo("IPA Tropical");
        assertThat(filtradas.get(0).cervezaNombre()).isEqualTo("Murken IPA");

        when(recetaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(r1));
        when(recetaRepository.saveAndFlush(r1)).thenReturn(r1);
        when(cervezaService.obtenerPorId(10L)).thenReturn(cerveza(10L, "Murken IPA"));

        RecetaResponse desactivada = recetaService.cambiarEstado(1L, false);
        assertThat(desactivada.activa()).isFalse();
    }
}
