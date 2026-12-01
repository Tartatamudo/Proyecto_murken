package com.murken.erp.insumos;

import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.repository.InsumoRepository;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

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
class InsumoControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private InsumoRepository insumoRepository;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        insumoRepository.deleteAll();
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        insumoRepository.deleteAll();
    }

    @Test
    void crearInsumoValidoDevuelve201ConStockCeroYEnAlerta() throws Exception {
        String body = """
                {
                  "nombre": "Malta Pale Ale",
                  "unidadMedida": "kg",
                  "stockMinimo": 25.500
                }
                """;

        mockMvc.perform(post("/api/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/insumos/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Malta Pale Ale"))
                .andExpect(jsonPath("$.unidadMedida").value("kg"))
                .andExpect(jsonPath("$.stockActual").value(0.0))
                .andExpect(jsonPath("$.stockMinimo").value(25.5))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.enAlerta").value(true));
    }

    @Test
    void crearInsumoConUnidadInvalidaDevuelve400ProblemDetail() throws Exception {
        String body = """
                {
                  "nombre": "Malta Negra",
                  "unidadMedida": "tonelada",
                  "stockMinimo": 10.000
                }
                """;

        mockMvc.perform(post("/api/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors.unidadMedida").value(containsString("kg, g, L, mL, unidad")));
    }

    @Test
    void crearInsumoConNombreDuplicadoDevuelve409ProblemDetail() throws Exception {
        insumoService.crear(new InsumoRequest("Lúpulo Citra", UnidadMedida.G, new BigDecimal("500.000")));

        String body = """
                {
                  "nombre": "lúpulo citra",
                  "unidadMedida": "g",
                  "stockMinimo": 100.000
                }
                """;

        mockMvc.perform(post("/api/insumos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Insumo duplicado"));
    }

    @Test
    void listarInsumosConFiltrosActivoYBusqueda() throws Exception {
        InsumoResponse pale = insumoService.crear(new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000")));
        InsumoResponse munich = insumoService.crear(new InsumoRequest("Malta Munich", UnidadMedida.KG, new BigDecimal("10.000")));
        insumoService.crear(new InsumoRequest("Levadura US-05", UnidadMedida.UNIDAD, new BigDecimal("5.000")));
        insumoService.cambiarEstado(munich.id(), false);

        mockMvc.perform(get("/api/insumos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/api/insumos").param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/insumos").param("activo", "false").param("q", "munich"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(munich.id()));

        mockMvc.perform(get("/api/insumos").param("q", "pale"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pale.id()));
    }

    @Test
    void obtenerPorIdExistenteEInexistente() throws Exception {
        InsumoResponse creado = insumoService.crear(new InsumoRequest("Agua Tratada", UnidadMedida.L, new BigDecimal("100.000")));

        mockMvc.perform(get("/api/insumos/{id}", creado.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(creado.id()))
                .andExpect(jsonPath("$.unidadMedida").value("L"));

        mockMvc.perform(get("/api/insumos/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Insumo no encontrado"));
    }

    @Test
    void actualizarInsumoConservaStockActualEIgnoraStockActualEnJson() throws Exception {
        InsumoResponse creado = insumoService.crear(new InsumoRequest("Extracto Malta", UnidadMedida.ML, new BigDecimal("50.000")));
        insumoService.crear(new InsumoRequest("Ácido Fosfórico", UnidadMedida.ML, new BigDecimal("10.000")));
        insumoService.aumentarStock(creado.id(), new BigDecimal("80.000"));

        String body = """
                {
                  "nombre": "Extracto Malta Líquido",
                  "unidadMedida": "mL",
                  "stockMinimo": 100.000,
                  "stockActual": 9999.000
                }
                """;

        mockMvc.perform(put("/api/insumos/{id}", creado.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Extracto Malta Líquido"))
                .andExpect(jsonPath("$.unidadMedida").value("mL"))
                .andExpect(jsonPath("$.stockActual").value(80.0))
                .andExpect(jsonPath("$.stockMinimo").value(100.0))
                .andExpect(jsonPath("$.enAlerta").value(true));

        String duplicadoBody = """
                {
                  "nombre": "Ácido Fosfórico",
                  "unidadMedida": "mL",
                  "stockMinimo": 10.000
                }
                """;

        mockMvc.perform(put("/api/insumos/{id}", creado.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicadoBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(put("/api/insumos/{id}", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void cambiarEstadoActivaDesactivaYDevuelve404SiNoExiste() throws Exception {
        InsumoResponse creado = insumoService.crear(new InsumoRequest("Tapón Corona", UnidadMedida.UNIDAD, new BigDecimal("200.000")));

        mockMvc.perform(patch("/api/insumos/{id}/estado", creado.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mockMvc.perform(patch("/api/insumos/{id}/estado", creado.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));

        mockMvc.perform(patch("/api/insumos/{id}/estado", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
