package com.murken.erp.dashboard;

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
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.service.VentaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class DashboardControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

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

    @Autowired
    private VentaService ventaService;

    private MockMvc mockMvc;

    private DatosEscenario datos;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        limpiarTablas();
        this.datos = poblarEscenarioIntegral();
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

    private DatosEscenario poblarEscenarioIntegral() {
        // Insumos:
        // - Malta Pale (min 10 kg): compra 50 kg, cocción usa 20 kg -> queda 30 kg (> mínimo, sin alerta)
        // - Lúpulo Citra (min 500 g): compra 800 g, cocción usa 300 g -> queda 500 g (== mínimo, alerta ACTIVA)
        // - Levadura US-05 (min 5 u): compra 2 u -> queda 2 u (< mínimo, alerta ACTIVA)
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000")));
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Citra", UnidadMedida.G, new BigDecimal("500.000")));
        InsumoResponse levadura = insumoService.crear(
                new InsumoRequest("Levadura US-05", UnidadMedida.UNIDAD, new BigDecimal("5.000")));

        compraService.registrar(new CompraRequest(
                malta.id(), new BigDecimal("50.000"), new BigDecimal("1500.00"), new BigDecimal("75000.00"), "Compra malta"));
        compraService.registrar(new CompraRequest(
                lupulo.id(), new BigDecimal("800.000"), new BigDecimal("35.00"), new BigDecimal("28000.00"), "Compra lúpulo"));
        compraService.registrar(new CompraRequest(
                levadura.id(), new BigDecimal("2.000"), new BigDecimal("4500.00"), new BigDecimal("9000.00"), "Compra levadura"));

        // Cervezas y receta
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));

        RecetaResponse recetaIpa = recetaService.crear(new RecetaRequest(
                "Receta IPA Base",
                ipa.id(),
                new BigDecimal("150.000"),
                List.of(
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("20.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("300.000"))
                )
        ));

        // Producción: descuenta insumos y suma 150 L IPA (+3 movimientos Kardex)
        produccionService.preparar(new PrepararProduccionRequest(recetaIpa.id(), "Cocción IPA #1"));

        // Saldo a granel para Stout: 100 L
        cervezaService.aumentarStockLitros(stout.id(), new BigDecimal("100.000"));

        // Embarrilado en 20 L, 30 L y 50 L (+6 movimientos Kardex):
        // - IPA: 150 L - 40 L (2x20L) - 60 L (2x30L) = 50 L a granel
        // - Stout: 100 L - 50 L (1x50L) = 50 L a granel
        barrilService.embarrilar(new EmbarrilarRequest(ipa.id(), CapacidadBarril.L20, 2, "Embarrilado 20L IPA"));
        barrilService.embarrilar(new EmbarrilarRequest(ipa.id(), CapacidadBarril.L30, 2, "Embarrilado 30L IPA"));
        barrilService.embarrilar(new EmbarrilarRequest(stout.id(), CapacidadBarril.L50, 1, "Embarrilado 50L Stout"));

        // Ventas: granel y barril (+2 movimientos Kardex -> total 14 movimientos en Kardex):
        // - IPA granel: 50 L - 15 L = 35 L a granel
        // - IPA barril 20 L: 2 - 1 = 1 barril lleno
        ventaService.registrar(new VentaRequest(
                ipa.id(),
                TipoVenta.GRANEL,
                new BigDecimal("15.000"),
                null,
                null,
                new BigDecimal("3500.00"),
                new BigDecimal("52500.00"),
                "Venta granel IPA"
        ));
        ventaService.registrar(new VentaRequest(
                ipa.id(),
                TipoVenta.BARRIL,
                null,
                20,
                1,
                new BigDecimal("65000.00"),
                new BigDecimal("65000.00"),
                "Venta barril 20L IPA"
        ));

        return new DatosEscenario(malta.id(), lupulo.id(), levadura.id(), ipa.id(), stout.id());
    }

    @Test
    void consultarDashboardSinParametrosDevuelveAlertasSaldosYHasta10OperacionesOrdenadasDesc() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAlertasActivas").value(2))
                .andExpect(jsonPath("$.alertasActivas", hasSize(2)))
                .andExpect(jsonPath("$.alertasActivas[*].insumoId", containsInAnyOrder(
                        datos.lupuloId().intValue(),
                        datos.levaduraId().intValue()
                )))
                .andExpect(jsonPath("$.saldos.insumos", hasSize(3)))
                .andExpect(jsonPath("$.saldos.cervezas", hasSize(2)))
                .andExpect(jsonPath("$.saldos.barriles", hasSize(3)))
                .andExpect(jsonPath("$.saldos.insumos[?(@.id == " + datos.maltaId() + ")].stockActual", containsInAnyOrder(30.0)))
                .andExpect(jsonPath("$.saldos.cervezas[?(@.id == " + datos.ipaId() + ")].stockLitros", containsInAnyOrder(35.0)))
                .andExpect(jsonPath("$.saldos.cervezas[?(@.id == " + datos.stoutId() + ")].stockLitros", containsInAnyOrder(50.0)))
                .andExpect(jsonPath("$.saldos.barriles[?(@.capacidadLitros == 20)].cantidadLlenos", containsInAnyOrder(1)))
                .andExpect(jsonPath("$.saldos.barriles[?(@.capacidadLitros == 30)].cantidadLlenos", containsInAnyOrder(2)))
                .andExpect(jsonPath("$.saldos.barriles[?(@.capacidadLitros == 50)].cantidadLlenos", containsInAnyOrder(1)))
                .andExpect(jsonPath("$.operacionesRecientes", hasSize(10)))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode operaciones = root.get("operacionesRecientes");
        assertOrdenDescendente(operaciones);

        // El movimiento más reciente corresponde a la última venta de barril 20 L
        assertThat(operaciones.get(0).get("origenTipo").asString()).isEqualTo("VENTA");
        assertThat(operaciones.get(0).get("itemTipo").asString()).isEqualTo("BARRIL");
        assertThat(operaciones.get(1).get("origenTipo").asString()).isEqualTo("VENTA");
        assertThat(operaciones.get(1).get("itemTipo").asString()).isEqualTo("CERVEZA");
    }

    @Test
    void consultarDashboardConLimite5DevuelveExactamenteLos5MovimientosMasRecientes() throws Exception {
        MvcResult completo = mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode top10 = objectMapper.readTree(completo.getResponse().getContentAsString()).get("operacionesRecientes");

        MvcResult limitado = mockMvc.perform(get("/api/dashboard").param("limiteOperaciones", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operacionesRecientes", hasSize(5)))
                .andReturn();
        JsonNode top5 = objectMapper.readTree(limitado.getResponse().getContentAsString()).get("operacionesRecientes");

        assertOrdenDescendente(top5);
        for (int i = 0; i < 5; i++) {
            assertThat(top5.get(i).get("id").asLong()).isEqualTo(top10.get(i).get("id").asLong());
        }
    }

    @Test
    void consultarDashboardConLimiteInvalidoORangoExcedidoDevuelve400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/dashboard").param("limiteOperaciones", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"))
                .andExpect(jsonPath("$.detail").value(containsString("1 y 50")));

        mockMvc.perform(get("/api/dashboard").param("limiteOperaciones", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Solicitud inválida"))
                .andExpect(jsonPath("$.detail").value(containsString("1 y 50")));

        mockMvc.perform(get("/api/dashboard").param("limiteOperaciones", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Parámetro inválido"))
                .andExpect(jsonPath("$.detail").value(containsString("limiteOperaciones")));
    }

    @Test
    void postSobreDashboardDevuelve405MethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/dashboard"))
                .andExpect(status().isMethodNotAllowed());
    }

    private static void assertOrdenDescendente(JsonNode operaciones) {
        for (int i = 0; i < operaciones.size() - 1; i++) {
            JsonNode actual = operaciones.get(i);
            JsonNode siguiente = operaciones.get(i + 1);
            OffsetDateTime fechaActual = OffsetDateTime.parse(actual.get("fecha").asString());
            OffsetDateTime fechaSiguiente = OffsetDateTime.parse(siguiente.get("fecha").asString());
            assertThat(fechaActual).isAfterOrEqualTo(fechaSiguiente);
            if (fechaActual.isEqual(fechaSiguiente)) {
                assertThat(actual.get("id").asLong()).isGreaterThan(siguiente.get("id").asLong());
            }
        }
    }

    private record DatosEscenario(
            Long maltaId,
            Long lupuloId,
            Long levaduraId,
            Long ipaId,
            Long stoutId
    ) {
    }
}
