package com.murken.erp.recetas;

import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import java.math.BigDecimal;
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
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class RecetaControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    private CervezaResponse ipa;
    private CervezaResponse amber;
    private InsumoResponse malta;
    private InsumoResponse lupulo;
    private InsumoResponse levadura;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        limpiarTablas();
        ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        amber = cervezaService.crear(new CervezaRequest("Murken Amber", "Amber Ale"));
        malta = insumoService.crear(new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000")));
        lupulo = insumoService.crear(new InsumoRequest("Lúpulo Cascade", UnidadMedida.G, new BigDecimal("100.000")));
        levadura = insumoService.crear(new InsumoRequest("Levadura US-05", UnidadMedida.UNIDAD, new BigDecimal("5.000")));
    }

    @AfterEach
    void tearDown() {
        limpiarTablas();
    }

    private void limpiarTablas() {
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM receta_insumos");
        jdbcTemplate.execute("DELETE FROM recetas");
        jdbcTemplate.execute("DELETE FROM compras");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    @Test
    void crearRecetaValidaDevuelve201YRechazaErroresDeValidacion400NotFound404YDuplicado409() throws Exception {
        String bodyValido = """
                {
                  "nombre": "  Receta IPA Casa  ",
                  "cervezaId": %d,
                  "litrosRendimiento": 100.500,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 25.000 },
                    { "insumoId": %d, "cantidad": 150.000 }
                  ]
                }
                """.formatted(ipa.id(), malta.id(), lupulo.id());

        MvcResult createdResult = mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyValido))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/recetas/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Receta IPA Casa"))
                .andExpect(jsonPath("$.cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.litrosRendimiento").value(100.5))
                .andExpect(jsonPath("$.activa").value(true))
                .andExpect(jsonPath("$.insumos", hasSize(2)))
                .andExpect(jsonPath("$.insumos[*].insumoNombre", containsInAnyOrder("Malta Pale", "Lúpulo Cascade")))
                .andExpect(jsonPath("$.insumos[*].unidadMedida", containsInAnyOrder("kg", "g")))
                .andReturn();

        JsonNode creada = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        assertThat(creada.get("id").asLong()).isPositive();

        // 400 Bad Request - lista vacía
        String listaVacia = """
                {
                  "nombre": "Sin Insumos",
                  "cervezaId": %d,
                  "litrosRendimiento": 50.000,
                  "insumos": []
                }
                """.formatted(ipa.id());
        mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(listaVacia))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.insumos").exists());

        // 400 Bad Request - insumoId duplicado
        String insumoDuplicado = """
                {
                  "nombre": "Con Insumo Repetido",
                  "cervezaId": %d,
                  "litrosRendimiento": 50.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 10.000 },
                    { "insumoId": %d, "cantidad": 5.000 }
                  ]
                }
                """.formatted(ipa.id(), malta.id(), malta.id());
        mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(insumoDuplicado))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"));

        // 404 Not Found - cerveza inexistente
        String cervezaInexistente = """
                {
                  "nombre": "Cerveza Fantasma",
                  "cervezaId": 99999,
                  "litrosRendimiento": 50.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 10.000 }
                  ]
                }
                """.formatted(malta.id());
        mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cervezaInexistente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Cerveza no encontrada"));

        // 404 Not Found - insumo inexistente
        String insumoInexistente = """
                {
                  "nombre": "Insumo Fantasma",
                  "cervezaId": %d,
                  "litrosRendimiento": 50.000,
                  "insumos": [
                    { "insumoId": 99999, "cantidad": 10.000 }
                  ]
                }
                """.formatted(ipa.id());
        mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(insumoInexistente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Insumo no encontrado"));

        // 409 Conflict - nombre duplicado (case-insensitive)
        String nombreDuplicado = """
                {
                  "nombre": "receta ipa casa",
                  "cervezaId": %d,
                  "litrosRendimiento": 80.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 15.000 }
                  ]
                }
                """.formatted(ipa.id(), malta.id());
        mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nombreDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Receta duplicada"));
    }

    @Test
    void consultarListadoConFiltrosYDetallePorId() throws Exception {
        long recetaIpaId = crearRecetaViaApi("IPA Verano", ipa.id(), "100.000", malta.id(), "20.000");
        long recetaAmberId = crearRecetaViaApi("Amber Otoño", amber.id(), "80.000", lupulo.id(), "120.000");

        mockMvc.perform(patch("/api/recetas/{id}/estado", recetaAmberId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activa\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activa").value(false));

        // Sin filtros (orden alfabético por nombre)
        mockMvc.perform(get("/api/recetas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nombre").value("Amber Otoño"))
                .andExpect(jsonPath("$[1].nombre").value("IPA Verano"));

        // Filtros activa, cervezaId y q
        mockMvc.perform(get("/api/recetas")
                        .param("activa", "true")
                        .param("cervezaId", ipa.id().toString())
                        .param("q", "verano"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(recetaIpaId))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$[0].litrosRendimiento").value(100.0))
                .andExpect(jsonPath("$[0].insumos", hasSize(1)));

        // Detalle por ID -> 200
        mockMvc.perform(get("/api/recetas/{id}", recetaIpaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recetaIpaId))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.litrosRendimiento").value(100.0))
                .andExpect(jsonPath("$.insumos[0].insumoId").value(malta.id()))
                .andExpect(jsonPath("$.insumos[0].insumoNombre").value("Malta Pale"))
                .andExpect(jsonPath("$.insumos[0].unidadMedida").value("kg"))
                .andExpect(jsonPath("$.insumos[0].cantidad").value(20.0));

        // Detalle inexistente -> 404
        mockMvc.perform(get("/api/recetas/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Receta no encontrada"));
    }

    @Test
    void editarRecetaReemplazaIngredientesSinViolacionUnicaYValidaErrores() throws Exception {
        // Receta inicial con malta + lúpulo
        String inicial = """
                {
                  "nombre": "Receta Original",
                  "cervezaId": %d,
                  "litrosRendimiento": 100.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 20.000 },
                    { "insumoId": %d, "cantidad": 100.000 }
                  ]
                }
                """.formatted(ipa.id(), malta.id(), lupulo.id());

        MvcResult postRes = mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inicial))
                .andExpect(status().isCreated())
                .andReturn();
        long recetaId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asLong();

        // Otra receta para probar conflicto de nombre en PUT
        crearRecetaViaApi("Otra Receta", amber.id(), "60.000", malta.id(), "10.000");

        // PUT manteniendo malta con cantidad modificada, quitando lúpulo y añadiendo levadura
        String actualizacion = """
                {
                  "nombre": "Receta Editada",
                  "cervezaId": %d,
                  "litrosRendimiento": 125.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 27.500 },
                    { "insumoId": %d, "cantidad": 3.000 }
                  ]
                }
                """.formatted(amber.id(), malta.id(), levadura.id());

        mockMvc.perform(put("/api/recetas/{id}", recetaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recetaId))
                .andExpect(jsonPath("$.nombre").value("Receta Editada"))
                .andExpect(jsonPath("$.cervezaId").value(amber.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken Amber"))
                .andExpect(jsonPath("$.litrosRendimiento").value(125.0))
                .andExpect(jsonPath("$.insumos", hasSize(2)))
                .andExpect(jsonPath("$.insumos[*].insumoId", containsInAnyOrder(malta.id().intValue(), levadura.id().intValue())))
                .andExpect(jsonPath("$.insumos[*].insumoNombre", containsInAnyOrder("Malta Pale", "Levadura US-05")));

        // Verificar en GET /{id} las cantidades actualizadas
        mockMvc.perform(get("/api/recetas/{id}", recetaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insumos", hasSize(2)))
                .andExpect(jsonPath("$.insumos[?(@.insumoId == %d)].cantidad", malta.id()).value(27.5))
                .andExpect(jsonPath("$.insumos[?(@.insumoId == %d)].cantidad", levadura.id()).value(3.0));

        // Verificar en BD que solo quedan exactamente 2 líneas para esa receta
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM receta_insumos WHERE receta_id = ?",
                Integer.class,
                recetaId
        );
        assertThat(count).isEqualTo(2);

        // PUT duplicado -> 409
        String putDuplicado = """
                {
                  "nombre": "otra receta",
                  "cervezaId": %d,
                  "litrosRendimiento": 100.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 10.000 }
                  ]
                }
                """.formatted(amber.id(), malta.id());
        mockMvc.perform(put("/api/recetas/{id}", recetaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Receta duplicada"));

        // PUT con insumos repetidos -> 400
        String putRepetidos = """
                {
                  "nombre": "Receta Editada",
                  "cervezaId": %d,
                  "litrosRendimiento": 100.000,
                  "insumos": [
                    { "insumoId": %d, "cantidad": 10.000 },
                    { "insumoId": %d, "cantidad": 5.000 }
                  ]
                }
                """.formatted(amber.id(), malta.id(), malta.id());
        mockMvc.perform(put("/api/recetas/{id}", recetaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putRepetidos))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // PUT receta inexistente -> 404
        mockMvc.perform(put("/api/recetas/{id}", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacion))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Receta no encontrada"));
    }

    @Test
    void cambiarEstadoRecetaDevuelve200Y404CuandoNoExiste() throws Exception {
        long recetaId = crearRecetaViaApi("Receta Estado", ipa.id(), "90.000", malta.id(), "18.000");

        mockMvc.perform(patch("/api/recetas/{id}/estado", recetaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activa\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recetaId))
                .andExpect(jsonPath("$.activa").value(false));

        mockMvc.perform(patch("/api/recetas/{id}/estado", recetaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activa\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recetaId))
                .andExpect(jsonPath("$.activa").value(true));

        mockMvc.perform(patch("/api/recetas/{id}/estado", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activa\": false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Receta no encontrada"));
    }

    private long crearRecetaViaApi(
            String nombre,
            Long cervezaId,
            String litrosRendimiento,
            Long insumoId,
            String cantidad
    ) throws Exception {
        String body = """
                {
                  "nombre": "%s",
                  "cervezaId": %d,
                  "litrosRendimiento": %s,
                  "insumos": [
                    { "insumoId": %d, "cantidad": %s }
                  ]
                }
                """.formatted(nombre, cervezaId, litrosRendimiento, insumoId, cantidad);
        MvcResult result = mockMvc.perform(post("/api/recetas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
