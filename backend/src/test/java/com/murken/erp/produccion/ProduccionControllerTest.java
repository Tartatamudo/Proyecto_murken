package com.murken.erp.produccion;

import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ProduccionControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private RecetaService recetaService;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        limpiarTablas();
    }

    @AfterEach
    void tearDown() {
        limpiarTablas();
    }

    private void limpiarTablas() {
        jdbcTemplate.execute("DELETE FROM produccion_insumos");
        jdbcTemplate.execute("DELETE FROM producciones");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM receta_insumos");
        jdbcTemplate.execute("DELETE FROM recetas");
        jdbcTemplate.execute("DELETE FROM compras");
        jdbcTemplate.execute("DELETE FROM ventas");
        jdbcTemplate.execute("DELETE FROM embarrilados");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    @Test
    void previsualizarConYSinFaltantesNoModificaStock() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000"))
        );
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Cascade", UnidadMedida.G, new BigDecimal("50.000"))
        );
        insumoService.aumentarStock(malta.id(), new BigDecimal("30.000"));
        insumoService.aumentarStock(lupulo.id(), new BigDecimal("40.000"));

        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        RecetaResponse receta = recetaService.crear(new RecetaRequest(
                "Receta IPA 100L",
                ipa.id(),
                new BigDecimal("100.000"),
                List.of(
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("25.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("120.000"))
                )
        ));

        // Con faltante en lúpulo
        mockMvc.perform(get("/api/producciones/previsualizar/{recetaId}", receta.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recetaId").value(receta.id()))
                .andExpect(jsonPath("$.recetaNombre").value("Receta IPA 100L"))
                .andExpect(jsonPath("$.recetaActiva").value(true))
                .andExpect(jsonPath("$.cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.litrosRendimiento").value(100.0))
                .andExpect(jsonPath("$.puedePreparar").value(false))
                .andExpect(jsonPath("$.insumos", hasSize(2)))
                .andExpect(jsonPath("$.faltantes", hasSize(1)))
                .andExpect(jsonPath("$.faltantes[0].insumoId").value(lupulo.id()))
                .andExpect(jsonPath("$.faltantes[0].nombre").value("Lúpulo Cascade"))
                .andExpect(jsonPath("$.faltantes[0].unidadMedida").value("g"))
                .andExpect(jsonPath("$.faltantes[0].requerido").value(120.0))
                .andExpect(jsonPath("$.faltantes[0].disponible").value(40.0))
                .andExpect(jsonPath("$.faltantes[0].faltante").value(80.0));

        // Comprar lúpulo suficiente y volver a previsualizar
        insumoService.aumentarStock(lupulo.id(), new BigDecimal("100.000"));

        mockMvc.perform(get("/api/producciones/previsualizar/{recetaId}", receta.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puedePreparar").value(true))
                .andExpect(jsonPath("$.faltantes", hasSize(0)));

        // Verificar que los saldos no mutaron por previsualizar
        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("30.000");
        assertThat(insumoService.obtenerPorId(lupulo.id()).stockActual()).isEqualByComparingTo("140.000");
        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("0.000");
    }

    @Test
    void prepararConStockInsuficienteEnDosInsumosRetorna409ConDetalleCompletoYNoMueveNada() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("5.000"))
        );
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Citra", UnidadMedida.G, new BigDecimal("20.000"))
        );
        InsumoResponse levadura = insumoService.crear(
                new InsumoRequest("Levadura Ale", UnidadMedida.UNIDAD, new BigDecimal("1.000"))
        );

        // Malta alcanza (50 >= 25), lúpulo falta (30 < 150), levadura falta (1 < 3)
        insumoService.aumentarStock(malta.id(), new BigDecimal("50.000"));
        insumoService.aumentarStock(lupulo.id(), new BigDecimal("30.000"));
        insumoService.aumentarStock(levadura.id(), new BigDecimal("1.000"));

        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        RecetaResponse receta = recetaService.crear(new RecetaRequest(
                "Receta IPA Faltante",
                ipa.id(),
                new BigDecimal("100.000"),
                List.of(
                        new RecetaInsumoRequest(levadura.id(), new BigDecimal("3.000")),
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("25.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("150.000"))
                )
        ));

        String body = """
                {
                  "recetaId": %d,
                  "observacion": "No debe persistirse"
                }
                """.formatted(receta.id());

        mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.recetaId").value(receta.id()))
                .andExpect(jsonPath("$.faltantes", hasSize(2)))
                .andExpect(jsonPath("$.faltantes[0].insumoId").value(lupulo.id()))
                .andExpect(jsonPath("$.faltantes[0].nombre").value("Lúpulo Citra"))
                .andExpect(jsonPath("$.faltantes[0].unidadMedida").value("g"))
                .andExpect(jsonPath("$.faltantes[0].requerido").value(150.0))
                .andExpect(jsonPath("$.faltantes[0].disponible").value(30.0))
                .andExpect(jsonPath("$.faltantes[0].faltante").value(120.0))
                .andExpect(jsonPath("$.faltantes[1].insumoId").value(levadura.id()))
                .andExpect(jsonPath("$.faltantes[1].nombre").value("Levadura Ale"))
                .andExpect(jsonPath("$.faltantes[1].unidadMedida").value("unidad"))
                .andExpect(jsonPath("$.faltantes[1].requerido").value(3.0))
                .andExpect(jsonPath("$.faltantes[1].disponible").value(1.0))
                .andExpect(jsonPath("$.faltantes[1].faltante").value(2.0));

        // Ningún saldo debe haber cambiado (incluida la malta que sí alcanzaba)
        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("50.000");
        assertThat(insumoService.obtenerPorId(lupulo.id()).stockActual()).isEqualByComparingTo("30.000");
        assertThat(insumoService.obtenerPorId(levadura.id()).stockActual()).isEqualByComparingTo("1.000");
        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("0.000");

        // No deben existir filas en producciones ni movimientos PRODUCCION en kardex_movimientos
        Integer totalProducciones = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM producciones", Integer.class);
        Integer totalProdInsumos = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM produccion_insumos", Integer.class);
        Integer totalKardexProd = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'PRODUCCION'",
                Integer.class
        );
        assertThat(totalProducciones).isZero();
        assertThat(totalProdInsumos).isZero();
        assertThat(totalKardexProd).isZero();
    }

    @Test
    void prepararExitosoDescuentaInsumosSumaCervezaRegistraKardexYActivaAlerta() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000"))
        );
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Mosaic", UnidadMedida.G, new BigDecimal("50.000"))
        );

        insumoService.aumentarStock(malta.id(), new BigDecimal("30.000"));
        insumoService.aumentarStock(lupulo.id(), new BigDecimal("200.000"));

        // Ambas por encima del mínimo -> 0 alertas activas
        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(0));

        CervezaResponse paleAle = cervezaService.crear(new CervezaRequest("Murken Pale Ale", "Pale Ale"));
        RecetaResponse receta = recetaService.crear(new RecetaRequest(
                "Receta Pale Ale 80L",
                paleAle.id(),
                new BigDecimal("80.000"),
                List.of(
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("22.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("100.000"))
                )
        ));

        String body = """
                {
                  "recetaId": %d,
                  "observacion": "  Cocción exitosa #1  "
                }
                """.formatted(receta.id());

        MvcResult postResult = mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/producciones/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.recetaId").value(receta.id()))
                .andExpect(jsonPath("$.recetaNombre").value("Receta Pale Ale 80L"))
                .andExpect(jsonPath("$.cervezaId").value(paleAle.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken Pale Ale"))
                .andExpect(jsonPath("$.litrosProducidos").value(80.0))
                .andExpect(jsonPath("$.stockCervezaResultante").value(80.0))
                .andExpect(jsonPath("$.observacion").value("Cocción exitosa #1"))
                .andExpect(jsonPath("$.insumos", hasSize(2)))
                .andReturn();

        JsonNode creada = objectMapper.readTree(postResult.getResponse().getContentAsString());
        long produccionId = creada.get("id").asLong();

        // Saldos actualizados: malta 30 - 22 = 8 (<= minimo 10 -> alerta), lupulo 200 - 100 = 100 (> 50)
        mockMvc.perform(get("/api/insumos/{id}", malta.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockActual").value(8.0))
                .andExpect(jsonPath("$.enAlerta").value(true));

        mockMvc.perform(get("/api/insumos/{id}", lupulo.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockActual").value(100.0))
                .andExpect(jsonPath("$.enAlerta").value(false));

        mockMvc.perform(get("/api/cervezas/{id}", paleAle.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockLitros").value(80.0));

        // Verificar Kardex: 2 SALIDA insumos + 1 ENTRADA cerveza con origen PRODUCCION
        mockMvc.perform(get("/api/kardex").param("origenTipo", "PRODUCCION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "CERVEZA")
                        .param("cervezaId", paleAle.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("PRODUCCION"))
                .andExpect(jsonPath("$.content[0].origenId").value(produccionId))
                .andExpect(jsonPath("$.content[0].cantidad").value(80.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(80.0));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "INSUMO")
                        .param("insumoId", malta.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("PRODUCCION"))
                .andExpect(jsonPath("$.content[0].origenId").value(produccionId))
                .andExpect(jsonPath("$.content[0].cantidad").value(22.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(8.0));

        // Alerta activa generada para malta
        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));
    }

    @Test
    void listarConFiltrosConsultarDetalleYValidarInactivosONotFound() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Base", UnidadMedida.KG, new BigDecimal("5.000"))
        );
        insumoService.aumentarStock(malta.id(), new BigDecimal("100.000"));

        CervezaResponse pilsner = cervezaService.crear(new CervezaRequest("Murken Pilsner", "Pilsner"));
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));

        RecetaResponse recetaPilsner = recetaService.crear(new RecetaRequest(
                "Receta Pilsner",
                pilsner.id(),
                new BigDecimal("50.000"),
                List.of(new RecetaInsumoRequest(malta.id(), new BigDecimal("10.000")))
        ));
        RecetaResponse recetaStout = recetaService.crear(new RecetaRequest(
                "Receta Stout",
                stout.id(),
                new BigDecimal("40.000"),
                List.of(new RecetaInsumoRequest(malta.id(), new BigDecimal("15.000")))
        ));

        MvcResult r1 = mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recetaId\": " + recetaPilsner.id() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long prod1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult r2 = mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recetaId\": " + recetaStout.id() + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long prod2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        jdbcTemplate.update(
                "UPDATE producciones SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-10T10:00:00Z")),
                prod1Id
        );
        jdbcTemplate.update(
                "UPDATE producciones SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-20T15:00:00Z")),
                prod2Id
        );

        // Orden descendente sin filtros
        mockMvc.perform(get("/api/producciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(prod2Id))
                .andExpect(jsonPath("$[1].id").value(prod1Id));

        // Filtro por recetaId + rango YYYY-MM-DD
        mockMvc.perform(get("/api/producciones")
                        .param("recetaId", recetaPilsner.id().toString())
                        .param("desde", "2026-11-10")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(prod1Id))
                .andExpect(jsonPath("$[0].recetaNombre").value("Receta Pilsner"))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken Pilsner"));

        // Filtro por cervezaId + rango ISO-8601
        mockMvc.perform(get("/api/producciones")
                        .param("cervezaId", stout.id().toString())
                        .param("desde", "2026-11-20T00:00:00Z")
                        .param("hasta", "2026-11-20T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(prod2Id));

        // Rango de fechas inválido -> 400
        mockMvc.perform(get("/api/producciones")
                        .param("desde", "2026-11-25")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isBadRequest());

        // Detalle existente y no existente
        mockMvc.perform(get("/api/producciones/{id}", prod1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(prod1Id))
                .andExpect(jsonPath("$.insumos", hasSize(1)));

        mockMvc.perform(get("/api/producciones/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Producción no encontrada"));

        mockMvc.perform(get("/api/producciones/previsualizar/{recetaId}", 99999L))
                .andExpect(status().isNotFound());

        // Receta inactiva -> 409
        recetaService.cambiarEstado(recetaPilsner.id(), false);
        mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recetaId\": " + recetaPilsner.id() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Receta inactiva"));

        // Cerveza inactiva -> 409
        cervezaService.cambiarEstado(stout.id(), false);
        mockMvc.perform(post("/api/producciones/preparar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recetaId\": " + recetaStout.id() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Cerveza inactiva"));
    }
}
