package com.murken.erp.barriles;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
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
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class BarrilControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private BarrilService barrilService;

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
        jdbcTemplate.execute("DELETE FROM embarrilados");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
    }

    @Test
    void primerEmbarriladoCreaBarrilesStockDescuentaGranelYRegistraAmbosMovimientosEnKardex() throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("150.000"));

        String body = """
                {
                  "cervezaId": %d,
                  "capacidadLitros": 30,
                  "cantidadBarriles": 3,
                  "observacion": "  Embarrilado inicial  "
                }
                """.formatted(ipa.id());

        MvcResult postResult = mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/barriles/embarrilados/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.barrilStockId").isNumber())
                .andExpect(jsonPath("$.capacidadLitros").value(30))
                .andExpect(jsonPath("$.cantidadBarriles").value(3))
                .andExpect(jsonPath("$.litrosTotales").value(90.0))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.observacion").value("Embarrilado inicial"))
                .andExpect(jsonPath("$.stockCervezaResultante").value(60.0))
                .andExpect(jsonPath("$.cantidadBarrilesResultante").value(3))
                .andExpect(jsonPath("$.anuladoEn").value(nullValue()))
                .andExpect(jsonPath("$.motivoAnulacion").value(nullValue()))
                .andReturn();

        JsonNode creado = objectMapper.readTree(postResult.getResponse().getContentAsString());
        long embarriladoId = creado.get("id").asLong();
        long barrilStockId = creado.get("barrilStockId").asLong();

        // Stock de cerveza descontado: 150 - 90 = 60 L
        mockMvc.perform(get("/api/cervezas/{id}", ipa.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockLitros").value(60.0));

        // Fila barriles_stock creada con 3 llenos de 30 L (90 L equivalentes)
        mockMvc.perform(get("/api/barriles/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(barrilStockId))
                .andExpect(jsonPath("$[0].cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$[0].capacidadLitros").value(30))
                .andExpect(jsonPath("$[0].cantidadLlenos").value(3))
                .andExpect(jsonPath("$[0].litrosEquivalentes").value(90.0));

        // Kardex registra exactamente 2 movimientos EMBARRILADO (SALIDA cerveza + ENTRADA barril)
        mockMvc.perform(get("/api/kardex").param("origenTipo", "EMBARRILADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "CERVEZA")
                        .param("cervezaId", ipa.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("EMBARRILADO"))
                .andExpect(jsonPath("$.content[0].origenId").value(embarriladoId))
                .andExpect(jsonPath("$.content[0].cantidad").value(90.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(60.0));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "BARRIL")
                        .param("cervezaId", ipa.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].barrilStockId").value(barrilStockId))
                .andExpect(jsonPath("$.content[0].capacidadBarrilLitros").value(30))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("EMBARRILADO"))
                .andExpect(jsonPath("$.content[0].origenId").value(embarriladoId))
                .andExpect(jsonPath("$.content[0].cantidad").value(3.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(3.0));
    }

    @Test
    void embarriladoConLitrosInsuficientesDevuelve409SinAlterarCervezaBarrilesNiKardex() throws Exception {
        CervezaResponse pilsner = cervezaService.crear(new CervezaRequest("Murken Pilsner", "Pilsner"));
        cervezaService.aumentarStockLitros(pilsner.id(), new BigDecimal("40.000"));

        String body = """
                {
                  "cervezaId": %d,
                  "capacidadLitros": 50,
                  "cantidadBarriles": 1
                }
                """.formatted(pilsner.id());

        mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock a granel insuficiente"))
                .andExpect(jsonPath("$.cervezaId").value(pilsner.id()))
                .andExpect(jsonPath("$.stockLitros").value(40.0))
                .andExpect(jsonPath("$.litrosSolicitados").value(50.0));

        assertThat(cervezaService.obtenerPorId(pilsner.id()).stockLitros()).isEqualByComparingTo("40.000");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM barriles_stock", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM embarrilados", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class)).isZero();
    }

    @Test
    void capacidadInvalidaYErroresDeValidacionDevuelven400ProblemDetail() throws Exception {
        CervezaResponse amber = cervezaService.crear(new CervezaRequest("Murken Amber", "Amber"));
        cervezaService.aumentarStockLitros(amber.id(), new BigDecimal("100.000"));

        // Capacidad inválida 25 en POST -> 400 ProblemDetail
        String capacidadInvalida = """
                {
                  "cervezaId": %d,
                  "capacidadLitros": 25,
                  "cantidadBarriles": 1
                }
                """.formatted(amber.id());

        mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(capacidadInvalida))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.detail").value(containsString("20, 30, 50")))
                .andExpect(jsonPath("$.errors.capacidadLitros").value(containsString("20, 30, 50")));

        // Capacidad inválida 25 en GET /stock -> 400 ProblemDetail
        mockMvc.perform(get("/api/barriles/stock").param("capacidadLitros", "25"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(containsString("20, 30, 50")));

        // Cantidad <= 0 -> 400
        String cantidadCero = """
                {
                  "cervezaId": %d,
                  "capacidadLitros": 20,
                  "cantidadBarriles": 0
                }
                """.formatted(amber.id());
        mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cantidadCero))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.cantidadBarriles").exists());

        // Cerveza inexistente -> 404
        mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cervezaId\": 99999, \"capacidadLitros\": 20, \"cantidadBarriles\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Cerveza no encontrada"));

        // Cerveza inactiva -> 409
        cervezaService.cambiarEstado(amber.id(), false);
        mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cervezaId\": " + amber.id() + ", \"capacidadLitros\": 20, \"cantidadBarriles\": 1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Cerveza inactiva"));
    }

    @Test
    void anulacionExitosaRestauraLitrosDescuentaBarrilesYRegistraKardexYRechazaSegundaAnulacion() throws Exception {
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));
        cervezaService.aumentarStockLitros(stout.id(), new BigDecimal("100.000"));

        MvcResult postResult = mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "capacidadLitros": 20,
                                  "cantidadBarriles": 3
                                }
                                """.formatted(stout.id())))
                .andExpect(status().isCreated())
                .andReturn();

        long embarriladoId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asLong();

        // Anulación exitosa -> 200 OK
        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", embarriladoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Cantidad mal ingresada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(embarriladoId))
                .andExpect(jsonPath("$.estado").value("ANULADO"))
                .andExpect(jsonPath("$.motivoAnulacion").value("Cantidad mal ingresada"))
                .andExpect(jsonPath("$.anuladoEn").value(notNullValue()))
                .andExpect(jsonPath("$.stockCervezaResultante").value(100.0))
                .andExpect(jsonPath("$.cantidadBarrilesResultante").value(0));

        assertThat(cervezaService.obtenerPorId(stout.id()).stockLitros()).isEqualByComparingTo("100.000");

        mockMvc.perform(get("/api/barriles/stock").param("cervezaId", stout.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].cantidadLlenos").value(0))
                .andExpect(jsonPath("$[0].litrosEquivalentes").value(0.0));

        // Kardex tiene ambos movimientos ANULACION_EMBARRILADO
        mockMvc.perform(get("/api/kardex").param("origenTipo", "ANULACION_EMBARRILADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "BARRIL")
                        .param("origenTipo", "ANULACION_EMBARRILADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenId").value(embarriladoId))
                .andExpect(jsonPath("$.content[0].cantidad").value(3.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(0.0));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "CERVEZA")
                        .param("origenTipo", "ANULACION_EMBARRILADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenId").value(embarriladoId))
                .andExpect(jsonPath("$.content[0].cantidad").value(60.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(100.0));

        // Segunda anulación -> 409 Conflict
        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", embarriladoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Reintento\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Embarrilado ya anulado"));

        // Anulación con motivo vacío -> 400, ID inexistente -> 404
        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", embarriladoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.motivo").exists());

        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"No existe\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Embarrilado no encontrado"));
    }

    @Test
    void anularCuandoBarrilesFueronDescontadosDevuelve409SinAlterarNada() throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken Session IPA", "Session IPA"));
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("120.000"));

        MvcResult postResult = mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "capacidadLitros": 30,
                                  "cantidadBarriles": 3
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isCreated())
                .andReturn();

        long embarriladoId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asLong();

        // Simular venta de 2 barriles de 30 L -> queda 1 disponible (< 3 del embarrilado)
        barrilService.descontarBarrilesLlenos(ipa.id(), CapacidadBarril.L30, 2);

        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", embarriladoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Intento tras venta\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock de barriles insuficiente"))
                .andExpect(jsonPath("$.cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$.capacidadLitros").value(30))
                .andExpect(jsonPath("$.disponibles").value(1))
                .andExpect(jsonPath("$.solicitados").value(3));

        // Verificar que no se modificó nada
        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("30.000");

        mockMvc.perform(get("/api/barriles/stock").param("cervezaId", ipa.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cantidadLlenos").value(1));

        mockMvc.perform(get("/api/barriles/embarrilados").param("cervezaId", ipa.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"))
                .andExpect(jsonPath("$[0].anuladoEn").value(nullValue()));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'ANULACION_EMBARRILADO'",
                Integer.class
        )).isZero();
    }

    @Test
    void listarStockYEmbarriladosConFiltrosYOrdenamiento() throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        CervezaResponse lager = cervezaService.crear(new CervezaRequest("Murken Lager", "Lager"));
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("200.000"));
        cervezaService.aumentarStockLitros(lager.id(), new BigDecimal("200.000"));

        MvcResult r1 = mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cervezaId\": " + ipa.id() + ", \"capacidadLitros\": 20, \"cantidadBarriles\": 2}"))
                .andExpect(status().isCreated())
                .andReturn();
        long emb1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult r2 = mockMvc.perform(post("/api/barriles/embarrilar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cervezaId\": " + lager.id() + ", \"capacidadLitros\": 50, \"cantidadBarriles\": 1}"))
                .andExpect(status().isCreated())
                .andReturn();
        long emb2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        jdbcTemplate.update(
                "UPDATE embarrilados SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-10T10:00:00Z")),
                emb1Id
        );
        jdbcTemplate.update(
                "UPDATE embarrilados SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-20T14:00:00Z")),
                emb2Id
        );

        // Anular el segundo embarrilado
        mockMvc.perform(post("/api/barriles/embarrilados/{id}/anular", emb2Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Corrección\"}"))
                .andExpect(status().isOk());

        // GET /stock sin filtros -> ordenado cervezaId ASC, capacidadLitros ASC
        mockMvc.perform(get("/api/barriles/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$[0].capacidadLitros").value(20))
                .andExpect(jsonPath("$[0].cantidadLlenos").value(2))
                .andExpect(jsonPath("$[1].cervezaId").value(lager.id()))
                .andExpect(jsonPath("$[1].capacidadLitros").value(50))
                .andExpect(jsonPath("$[1].cantidadLlenos").value(0));

        // GET /stock con filtros cervezaId y capacidadLitros
        mockMvc.perform(get("/api/barriles/stock")
                        .param("cervezaId", ipa.id().toString())
                        .param("capacidadLitros", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken IPA"));

        // GET /embarrilados sin filtros -> fecha DESC
        mockMvc.perform(get("/api/barriles/embarrilados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(emb2Id))
                .andExpect(jsonPath("$[1].id").value(emb1Id));

        // GET /embarrilados con filtros cervezaId + estado + rango YYYY-MM-DD
        mockMvc.perform(get("/api/barriles/embarrilados")
                        .param("cervezaId", ipa.id().toString())
                        .param("estado", "ACTIVO")
                        .param("desde", "2026-11-10")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(emb1Id));

        // GET /embarrilados con estado ANULADO + ISO-8601
        mockMvc.perform(get("/api/barriles/embarrilados")
                        .param("estado", "ANULADO")
                        .param("desde", "2026-11-20T00:00:00Z")
                        .param("hasta", "2026-11-20T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(emb2Id));

        // Rango de fechas inválido -> 400
        mockMvc.perform(get("/api/barriles/embarrilados")
                        .param("desde", "2026-11-25")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isBadRequest());
    }
}
