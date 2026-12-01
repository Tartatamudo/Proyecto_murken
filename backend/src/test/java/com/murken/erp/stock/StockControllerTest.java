package com.murken.erp.stock;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.service.CompraService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.service.ProduccionService;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class StockControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private CompraService compraService;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private RecetaService recetaService;

    @Autowired
    private ProduccionService produccionService;

    @Autowired
    private BarrilService barrilService;

    private MockMvc mockMvc;

    private DatosEscenario datos;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        limpiarTablas();
        this.datos = poblarEscenarioReal();
    }

    @AfterEach
    void tearDown() {
        limpiarTablas();
    }

    private void limpiarTablas() {
        jdbcTemplate.execute("DELETE FROM ventas");
        jdbcTemplate.execute("DELETE FROM embarrilados");
        jdbcTemplate.execute("DELETE FROM produccion_insumos");
        jdbcTemplate.execute("DELETE FROM producciones");
        jdbcTemplate.execute("DELETE FROM receta_insumos");
        jdbcTemplate.execute("DELETE FROM recetas");
        jdbcTemplate.execute("DELETE FROM compras");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    private DatosEscenario poblarEscenarioReal() {
        // Insumos: sobre mínimo, en mínimo exacto, bajo mínimo e inactivo
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000")));
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Citra", UnidadMedida.G, new BigDecimal("500.000")));
        InsumoResponse levadura = insumoService.crear(
                new InsumoRequest("Levadura US-05", UnidadMedida.UNIDAD, new BigDecimal("5.000")));
        InsumoResponse clarificante = insumoService.crear(
                new InsumoRequest("Malta Caramel Inactiva", UnidadMedida.KG, new BigDecimal("5.000")));

        // Compras reales:
        // Malta: compra 45 kg, receta usa 20 kg -> queda 25 kg (> min 10 kg, sin alerta)
        compraService.registrar(new CompraRequest(
                malta.id(), new BigDecimal("45.000"), new BigDecimal("1500.00"), new BigDecimal("67500.00"), "Compra malta"));
        // Lúpulo: compra 800 g, receta usa 300 g -> queda 500 g (== min 500 g, en alerta)
        compraService.registrar(new CompraRequest(
                lupulo.id(), new BigDecimal("800.000"), new BigDecimal("35.00"), new BigDecimal("28000.00"), "Compra lúpulo"));
        // Levadura: compra 2 unidades (< min 5, en alerta)
        compraService.registrar(new CompraRequest(
                levadura.id(), new BigDecimal("2.000"), new BigDecimal("4500.00"), new BigDecimal("9000.00"), "Compra levadura"));
        insumoService.cambiarEstado(clarificante.id(), false);

        // Cervezas
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));
        CervezaResponse amberInactiva = cervezaService.crear(new CervezaRequest("Murken Amber Antigua", "Amber"));
        cervezaService.cambiarEstado(amberInactiva.id(), false);

        // Receta y producción real para Murken IPA (rinde 150 L)
        RecetaResponse recetaIpa = recetaService.crear(new RecetaRequest(
                "Receta IPA Base",
                ipa.id(),
                new BigDecimal("150.000"),
                List.of(
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("20.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("300.000"))
                )
        ));
        produccionService.preparar(new PrepararProduccionRequest(recetaIpa.id(), "Cocción IPA"));

        // Saldo a granel directo para Stout (120 L)
        cervezaService.aumentarStockLitros(stout.id(), new BigDecimal("120.000"));

        // Embarrilados:
        // IPA: 150 L - (2*20 + 2*30 = 100 L) = 50 L a granel restantes
        barrilService.embarrilar(new EmbarrilarRequest(ipa.id(), CapacidadBarril.L20, 2, "Barriles 20L IPA"));
        barrilService.embarrilar(new EmbarrilarRequest(ipa.id(), CapacidadBarril.L30, 2, "Barriles 30L IPA"));
        // Stout: 120 L - (1*50 = 50 L) = 70 L a granel restantes
        barrilService.embarrilar(new EmbarrilarRequest(stout.id(), CapacidadBarril.L50, 1, "Barril 50L Stout"));

        return new DatosEscenario(malta.id(), lupulo.id(), levadura.id(), clarificante.id(), ipa.id(), stout.id(), amberInactiva.id());
    }

    @Test
    void consultarStockGlobalDevuelveTresInventariosConsistentesConSaldosReales() throws Exception {
        mockMvc.perform(get("/api/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insumos", hasSize(4)))
                .andExpect(jsonPath("$.cervezas", hasSize(3)))
                .andExpect(jsonPath("$.barriles", hasSize(3)))
                // Insumos ordenados alfabéticamente por InsumoService: Levadura, Lúpulo, Malta Caramel, Malta Pale
                .andExpect(jsonPath("$.insumos[0].id").value(datos.levaduraId()))
                .andExpect(jsonPath("$.insumos[0].unidadMedida").value("unidad"))
                .andExpect(jsonPath("$.insumos[0].stockActual").value(2.0))
                .andExpect(jsonPath("$.insumos[0].stockMinimo").value(5.0))
                .andExpect(jsonPath("$.insumos[0].enAlerta").value(true))
                .andExpect(jsonPath("$.insumos[0].updatedAt").value(notNullValue()))
                .andExpect(jsonPath("$.insumos[1].id").value(datos.lupuloId()))
                .andExpect(jsonPath("$.insumos[1].unidadMedida").value("g"))
                .andExpect(jsonPath("$.insumos[1].stockActual").value(500.0))
                .andExpect(jsonPath("$.insumos[1].enAlerta").value(true))
                .andExpect(jsonPath("$.insumos[3].id").value(datos.maltaId()))
                .andExpect(jsonPath("$.insumos[3].unidadMedida").value("kg"))
                .andExpect(jsonPath("$.insumos[3].stockActual").value(25.0))
                .andExpect(jsonPath("$.insumos[3].enAlerta").value(false))
                // Cervezas ordenadas alfabéticamente: Amber Antigua (0 L), IPA (50 L), Stout (70 L)
                .andExpect(jsonPath("$.cervezas[?(@.id == " + datos.ipaId() + ")].stockLitros", containsInAnyOrder(50.0)))
                .andExpect(jsonPath("$.cervezas[?(@.id == " + datos.stoutId() + ")].stockLitros", containsInAnyOrder(70.0)))
                // Barriles llenos
                .andExpect(jsonPath("$.barriles[0].cervezaId").value(datos.ipaId()))
                .andExpect(jsonPath("$.barriles[0].cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.barriles[0].capacidadLitros").value(20))
                .andExpect(jsonPath("$.barriles[0].cantidadLlenos").value(2))
                .andExpect(jsonPath("$.barriles[0].litrosEquivalentes").value(40.0))
                .andExpect(jsonPath("$.barriles[1].capacidadLitros").value(30))
                .andExpect(jsonPath("$.barriles[1].cantidadLlenos").value(2))
                .andExpect(jsonPath("$.barriles[1].litrosEquivalentes").value(60.0))
                .andExpect(jsonPath("$.barriles[2].cervezaId").value(datos.stoutId()))
                .andExpect(jsonPath("$.barriles[2].capacidadLitros").value(50))
                .andExpect(jsonPath("$.barriles[2].cantidadLlenos").value(1))
                .andExpect(jsonPath("$.barriles[2].litrosEquivalentes").value(50.0));
    }

    @Test
    void filtrarInsumosSoloEnAlertaYPorActivosYTexto() throws Exception {
        mockMvc.perform(get("/api/stock/insumos").param("soloEnAlerta", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(
                        datos.levaduraId().intValue(),
                        datos.lupuloId().intValue(),
                        datos.inactivoId().intValue()
                )));

        mockMvc.perform(get("/api/stock/insumos")
                        .param("soloActivos", "true")
                        .param("q", "malta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(datos.maltaId()))
                .andExpect(jsonPath("$[0].nombre").value("Malta Pale"))
                .andExpect(jsonPath("$[0].activo").value(true));
    }

    @Test
    void filtrarCervezasPorActivosYTexto() throws Exception {
        mockMvc.perform(get("/api/stock/cervezas")
                        .param("soloActivos", "true")
                        .param("q", "murken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(
                        datos.ipaId().intValue(),
                        datos.stoutId().intValue()
                )));
    }

    @Test
    void filtrarBarrilesPorCervezaCapacidadYTexto() throws Exception {
        mockMvc.perform(get("/api/stock/barriles")
                        .param("cervezaId", datos.ipaId().toString())
                        .param("capacidadLitros", "30")
                        .param("q", "ipa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].cervezaId").value(datos.ipaId()))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$[0].capacidadLitros").value(30))
                .andExpect(jsonPath("$[0].cantidadLlenos").value(2))
                .andExpect(jsonPath("$[0].litrosEquivalentes").value(60.0));
    }

    @Test
    void consultarBarrilesConCapacidadInvalidaDevuelve400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/stock/barriles").param("capacidadLitros", "25"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"))
                .andExpect(jsonPath("$.detail").value(containsString("25")));

        mockMvc.perform(get("/api/stock/barriles").param("capacidadLitros", "no-numero"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Parámetro inválido"))
                .andExpect(jsonPath("$.detail").value(containsString("capacidadLitros")));
    }

    @Test
    void postSobreStockDevuelve405MethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/stock"))
                .andExpect(status().isMethodNotAllowed());
    }

    private record DatosEscenario(
            Long maltaId,
            Long lupuloId,
            Long levaduraId,
            Long inactivoId,
            Long ipaId,
            Long stoutId,
            Long amberInactivaId
    ) {
    }
}
