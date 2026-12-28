package com.murken.erp.cervezas;

import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.shared.TestDatabaseCleaner;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CervezaControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        TestDatabaseCleaner.cleanAll(jdbcTemplate);
    }

    @AfterEach
    void tearDown() {
        TestDatabaseCleaner.cleanAll(jdbcTemplate);
    }

    @Test
    void crearCervezaValidaDevuelve201ConStockCeroLitrosYActivo() throws Exception {
        String body = """
                {
                  "nombre": "Murken Golden",
                  "estilo": "Golden Ale"
                }
                """;

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/cervezas/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Murken Golden"))
                .andExpect(jsonPath("$.estilo").value("Golden Ale"))
                .andExpect(jsonPath("$.stockLitros").value(0.0))
                .andExpect(jsonPath("$.activo").value(true));

        String sinEstilo = """
                {
                  "nombre": "Murken Pilsen",
                  "estilo": "   "
                }
                """;

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinEstilo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Murken Pilsen"))
                .andExpect(jsonPath("$.estilo").value(nullValue()))
                .andExpect(jsonPath("$.stockLitros").value(0.0));
    }

    @Test
    void crearCervezaConDatosInvalidosDevuelve400ProblemDetail() throws Exception {
        String nombreVacio = """
                {
                  "nombre": "   ",
                  "estilo": "IPA"
                }
                """;

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nombreVacio))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors.nombre").exists());

        String estiloLargo = """
                {
                  "nombre": "Murken Experimental",
                  "estilo": "%s"
                }
                """.formatted("A".repeat(81));

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estiloLargo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors.estilo").exists());

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-invalido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"));
    }

    @Test
    void crearCervezaConNombreDuplicadoDevuelve409ProblemDetail() throws Exception {
        cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));

        String body = """
                {
                  "nombre": "murken ipa",
                  "estilo": "Session IPA"
                }
                """;

        mockMvc.perform(post("/api/cervezas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Cerveza duplicada"));
    }

    @Test
    void listarCervezasConFiltrosActivoYBusqueda() throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        CervezaResponse amber = cervezaService.crear(new CervezaRequest("Murken Amber", "Amber Ale"));
        cervezaService.crear(new CervezaRequest("Lager del Sur", "Lager"));
        cervezaService.cambiarEstado(amber.id(), false);

        mockMvc.perform(get("/api/cervezas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/api/cervezas").param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/cervezas").param("activo", "false").param("q", "amber"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(amber.id()));

        mockMvc.perform(get("/api/cervezas").param("q", "ipa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ipa.id()));
    }

    @Test
    void obtenerPorIdExistenteEInexistente() throws Exception {
        CervezaResponse creada = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));

        mockMvc.perform(get("/api/cervezas/{id}", creada.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(creada.id()))
                .andExpect(jsonPath("$.nombre").value("Murken Stout"))
                .andExpect(jsonPath("$.estilo").value("Stout"));

        mockMvc.perform(get("/api/cervezas/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Cerveza no encontrada"));
    }

    @Test
    void actualizarCervezaConservaStockLitrosEIgnoraStockLitrosEnJson() throws Exception {
        CervezaResponse creada = cervezaService.crear(new CervezaRequest("Murken Blonde", "Blonde"));
        cervezaService.crear(new CervezaRequest("Murken Porter", "Porter"));
        cervezaService.aumentarStockLitros(creada.id(), new BigDecimal("150.000"));

        String body = """
                {
                  "nombre": "Murken Blonde Especial",
                  "estilo": "Blonde Ale",
                  "stockLitros": 9999.000
                }
                """;

        mockMvc.perform(put("/api/cervezas/{id}", creada.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Murken Blonde Especial"))
                .andExpect(jsonPath("$.estilo").value("Blonde Ale"))
                .andExpect(jsonPath("$.stockLitros").value(150.0));

        String duplicadoBody = """
                {
                  "nombre": "Murken Porter",
                  "estilo": "Porter"
                }
                """;

        mockMvc.perform(put("/api/cervezas/{id}", creada.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicadoBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(put("/api/cervezas/{id}", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void cambiarEstadoActivaDesactivaYDevuelve404SiNoExiste() throws Exception {
        CervezaResponse creada = cervezaService.crear(new CervezaRequest("Murken Weiss", "Hefeweizen"));

        mockMvc.perform(patch("/api/cervezas/{id}/estado", creada.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mockMvc.perform(patch("/api/cervezas/{id}/estado", creada.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(patch("/api/cervezas/{id}/estado", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
