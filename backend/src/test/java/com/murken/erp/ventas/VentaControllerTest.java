package com.murken.erp.ventas;

import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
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
class VentaControllerTest {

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
        jdbcTemplate.execute("DELETE FROM ventas");
        jdbcTemplate.execute("DELETE FROM embarrilados");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
    }

    @Test
    void ventaGranelYAnulacionActualizanLitrosKardexYRechazanSegundaAnulacion() throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("100.000"));

        String body = """
                {
                  "cervezaId": %d,
                  "tipoVenta": "GRANEL",
                  "litros": 35.500,
                  "precioUnitario": 3200.00,
                  "precioTotal": 113600.00,
                  "observacion": "  Venta barra local  "
                }
                """.formatted(ipa.id());

        MvcResult postResult = mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/ventas/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.cervezaId").value(ipa.id()))
                .andExpect(jsonPath("$.cervezaNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.tipoVenta").value("GRANEL"))
                .andExpect(jsonPath("$.barrilStockId").value(nullValue()))
                .andExpect(jsonPath("$.capacidadBarrilLitros").value(nullValue()))
                .andExpect(jsonPath("$.cantidadBarriles").value(nullValue()))
                .andExpect(jsonPath("$.litros").value(35.5))
                .andExpect(jsonPath("$.precioUnitario").value(3200.0))
                .andExpect(jsonPath("$.precioTotal").value(113600.0))
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.observacion").value("Venta barra local"))
                .andExpect(jsonPath("$.stockLitrosResultante").value(64.5))
                .andExpect(jsonPath("$.cantidadBarrilesResultante").value(nullValue()))
                .andExpect(jsonPath("$.anuladaEn").value(nullValue()))
                .andExpect(jsonPath("$.motivoAnulacion").value(nullValue()))
                .andReturn();

        long ventaId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asLong();

        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("64.500");

        // Kardex registra SALIDA / CERVEZA / VENTA
        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "CERVEZA")
                        .param("origenTipo", "VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenId").value(ventaId))
                .andExpect(jsonPath("$.content[0].cantidad").value(35.5))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(64.5));

        // Anulación -> 200 OK y devuelve litros
        mockMvc.perform(post("/api/ventas/{id}/anular", ventaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Cliente canceló pedido\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ventaId))
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.motivoAnulacion").value("Cliente canceló pedido"))
                .andExpect(jsonPath("$.anuladaEn").value(notNullValue()))
                .andExpect(jsonPath("$.stockLitrosResultante").value(100.0));

        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("100.000");

        // Kardex registra ENTRADA / CERVEZA / ANULACION_VENTA
        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "CERVEZA")
                        .param("origenTipo", "ANULACION_VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenId").value(ventaId))
                .andExpect(jsonPath("$.content[0].cantidad").value(35.5))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(100.0));

        // Segunda anulación -> 409 Conflict sin volver a devolver stock
        mockMvc.perform(post("/api/ventas/{id}/anular", ventaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Reintento\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Venta ya anulada"));

        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("100.000");
    }

    @Test
    void ventaBarrilYAnulacionActualizanBarrilesStockKardexYCalculanLitrosAutoritativamente() throws Exception {
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));
        cervezaService.aumentarStockLitros(stout.id(), new BigDecimal("200.000"));
        var embarrilado = barrilService.embarrilar(new EmbarrilarRequest(stout.id(), CapacidadBarril.L30, 5, null));
        long barrilStockId = embarrilado.barrilStockId();

        String body = """
                {
                  "cervezaId": %d,
                  "tipoVenta": "BARRIL",
                  "litros": 12.000,
                  "capacidadBarrilLitros": 30,
                  "cantidadBarriles": 2,
                  "precioUnitario": 85000.00,
                  "precioTotal": 170000.00,
                  "observacion": "Evento corporativo"
                }
                """.formatted(stout.id());

        MvcResult postResult = mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/ventas/")))
                .andExpect(jsonPath("$.tipoVenta").value("BARRIL"))
                .andExpect(jsonPath("$.barrilStockId").value(barrilStockId))
                .andExpect(jsonPath("$.capacidadBarrilLitros").value(30))
                .andExpect(jsonPath("$.cantidadBarriles").value(2))
                .andExpect(jsonPath("$.litros").value(60.0))
                .andExpect(jsonPath("$.precioUnitario").value(85000.0))
                .andExpect(jsonPath("$.precioTotal").value(170000.0))
                .andExpect(jsonPath("$.cantidadBarrilesResultante").value(3))
                .andExpect(jsonPath("$.stockLitrosResultante").value(nullValue()))
                .andReturn();

        JsonNode creada = objectMapper.readTree(postResult.getResponse().getContentAsString());
        long ventaId = creada.get("id").asLong();

        // Verificar barriles_stock descontado de 5 a 3
        mockMvc.perform(get("/api/barriles/stock").param("cervezaId", stout.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cantidadLlenos").value(3));

        // Kardex registra SALIDA / BARRIL / VENTA con cantidad = 2 y saldo = 3
        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "BARRIL")
                        .param("origenTipo", "VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].barrilStockId").value(barrilStockId))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenId").value(ventaId))
                .andExpect(jsonPath("$.content[0].cantidad").value(2.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(3.0));

        // Anulación -> 200 OK devuelve 2 barriles (queda en 5) y registra ENTRADA / BARRIL / ANULACION_VENTA
        mockMvc.perform(post("/api/ventas/{id}/anular", ventaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Devolución previa a despacho\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.cantidadBarrilesResultante").value(5));

        mockMvc.perform(get("/api/barriles/stock").param("cervezaId", stout.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cantidadLlenos").value(5));

        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "BARRIL")
                        .param("origenTipo", "ANULACION_VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].barrilStockId").value(barrilStockId))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenId").value(ventaId))
                .andExpect(jsonPath("$.content[0].cantidad").value(2.0))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(5.0));
    }

    @Test
    void rechaza409PorStockInsuficienteEnGranelYBarrilSinModificarStockVentasNiKardex() throws Exception {
        CervezaResponse pilsner = cervezaService.crear(new CervezaRequest("Murken Pilsner", "Pilsner"));
        cervezaService.aumentarStockLitros(pilsner.id(), new BigDecimal("80.000"));
        barrilService.embarrilar(new EmbarrilarRequest(pilsner.id(), CapacidadBarril.L50, 1, null));
        // Quedan 30 L a granel y 1 barril de 50 L

        int movimientosPrevios = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class);

        // Granel insuficiente: pide 40 L cuando hay 30 L -> 409
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 40.000,
                                  "precioUnitario": 3000.00,
                                  "precioTotal": 120000.00
                                }
                                """.formatted(pilsner.id())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock a granel insuficiente"))
                .andExpect(jsonPath("$.stockLitros").value(30.0))
                .andExpect(jsonPath("$.litrosSolicitados").value(40.0));

        // Barril insuficiente: pide 2 barriles de 50 L cuando hay 1 -> 409
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "BARRIL",
                                  "capacidadBarrilLitros": 50,
                                  "cantidadBarriles": 2,
                                  "precioUnitario": 140000.00,
                                  "precioTotal": 280000.00
                                }
                                """.formatted(pilsner.id())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock de barriles insuficiente"))
                .andExpect(jsonPath("$.capacidadLitros").value(50))
                .andExpect(jsonPath("$.disponibles").value(1))
                .andExpect(jsonPath("$.solicitados").value(2));

        assertThat(cervezaService.obtenerPorId(pilsner.id()).stockLitros()).isEqualByComparingTo("30.000");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ventas", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class))
                .isEqualTo(movimientosPrevios);
    }

    @Test
    void filtrosListarDetalle404YValidaciones400Y409() throws Exception {
        CervezaResponse amber = cervezaService.crear(new CervezaRequest("Murken Amber", "Amber"));
        CervezaResponse blond = cervezaService.crear(new CervezaRequest("Murken Blond", "Blond"));
        cervezaService.aumentarStockLitros(amber.id(), new BigDecimal("200.000"));
        cervezaService.aumentarStockLitros(blond.id(), new BigDecimal("200.000"));
        barrilService.embarrilar(new EmbarrilarRequest(blond.id(), CapacidadBarril.L20, 4, null));

        MvcResult r1 = mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 10.000,
                                  "precioUnitario": 3000.00,
                                  "precioTotal": 30000.00
                                }
                                """.formatted(amber.id())))
                .andExpect(status().isCreated())
                .andReturn();
        long venta1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult r2 = mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "BARRIL",
                                  "capacidadBarrilLitros": 20,
                                  "cantidadBarriles": 2,
                                  "precioUnitario": 60000.00,
                                  "precioTotal": 120000.00
                                }
                                """.formatted(blond.id())))
                .andExpect(status().isCreated())
                .andReturn();
        long venta2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        jdbcTemplate.update(
                "UPDATE ventas SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-10T10:00:00Z")),
                venta1Id
        );
        jdbcTemplate.update(
                "UPDATE ventas SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-20T14:00:00Z")),
                venta2Id
        );

        mockMvc.perform(post("/api/ventas/{id}/anular", venta2Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Anulación de prueba\"}"))
                .andExpect(status().isOk());

        // GET sin filtros -> fecha DESC
        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(venta2Id))
                .andExpect(jsonPath("$[1].id").value(venta1Id));

        // Filtros combinados: cervezaId + tipoVenta + estado + rango YYYY-MM-DD
        mockMvc.perform(get("/api/ventas")
                        .param("cervezaId", amber.id().toString())
                        .param("tipoVenta", "GRANEL")
                        .param("estado", "ACTIVA")
                        .param("desde", "2026-11-10")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(venta1Id))
                .andExpect(jsonPath("$[0].cervezaNombre").value("Murken Amber"));

        mockMvc.perform(get("/api/ventas")
                        .param("tipoVenta", "BARRIL")
                        .param("estado", "ANULADA")
                        .param("desde", "2026-11-20T00:00:00Z")
                        .param("hasta", "2026-11-20T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(venta2Id));

        // Detalle 200 y 404
        mockMvc.perform(get("/api/ventas/{id}", venta1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(venta1Id));

        mockMvc.perform(get("/api/ventas/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Venta no encontrada"));

        // Validaciones 400
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "BARRIL",
                                  "capacidadBarrilLitros": 25,
                                  "cantidadBarriles": 1,
                                  "precioUnitario": 50000.00,
                                  "precioTotal": 50000.00
                                }
                                """.formatted(amber.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("20, 30, 50")));

        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "precioUnitario": 3000.00,
                                  "precioTotal": 30000.00
                                }
                                """.formatted(amber.id())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/ventas/{id}/anular", venta1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.motivo").exists());

        mockMvc.perform(get("/api/ventas")
                        .param("desde", "2026-11-25")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isBadRequest());

        // Cerveza inexistente 404 y cerveza inactiva 409
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": 99999,
                                  "tipoVenta": "GRANEL",
                                  "litros": 5.000,
                                  "precioUnitario": 3000.00,
                                  "precioTotal": 15000.00
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Cerveza no encontrada"));

        cervezaService.cambiarEstado(amber.id(), false);
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 5.000,
                                  "precioUnitario": 3000.00,
                                  "precioTotal": 15000.00
                                }
                                """.formatted(amber.id())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Cerveza inactiva"));
    }

    @Test
    void rechazaPrecioTotalInconsistenteCon400EnGranelYBarrilSinMoverStockNiKardexYAceptaToleranciaYHalfUp()
            throws Exception {
        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("Murken Precio Test", "IPA"));
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("150.000"));
        barrilService.embarrilar(new EmbarrilarRequest(ipa.id(), CapacidadBarril.L30, 5, null));
        // Quedan 0 L? No: 150 - (5*30=150) = 0; aumentamos 50 L para ventas a granel
        cervezaService.aumentarStockLitros(ipa.id(), new BigDecimal("50.000"));
        int movimientosPrevios = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class);

        // Rechazo GRANEL: 15.000 * 2500.00 = 37500.00 != 1.00
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 15.000,
                                  "precioUnitario": 2500.00,
                                  "precioTotal": 1.00
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors.precioTotal").exists());

        // Rechazo GRANEL límites ±0.02 (1.005 * 1.01 = 1.01505 -> 1.02)
        for (String totalInvalido : new String[]{"1.04", "1.00"}) {
            mockMvc.perform(post("/api/ventas")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "cervezaId": %d,
                                      "tipoVenta": "GRANEL",
                                      "litros": 1.005,
                                      "precioUnitario": 1.01,
                                      "precioTotal": %s
                                    }
                                    """.formatted(ipa.id(), totalInvalido)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors.precioTotal").exists());
        }

        // Rechazo BARRIL: 2 * 85000.00 = 170000.00 != 100.00 y ±0.02
        for (String totalInvalido : new String[]{"100.00", "170000.02", "169999.98"}) {
            mockMvc.perform(post("/api/ventas")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "cervezaId": %d,
                                      "tipoVenta": "BARRIL",
                                      "capacidadBarrilLitros": 30,
                                      "cantidadBarriles": 2,
                                      "precioUnitario": 85000.00,
                                      "precioTotal": %s
                                    }
                                    """.formatted(ipa.id(), totalInvalido)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors.precioTotal").exists());
        }

        // Verificar que no se descontó stock/barriles ni se registraron ventas/Kardex
        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("50.000");
        assertThat(barrilService.listarStock(ipa.id(), CapacidadBarril.L30).getFirst().cantidadLlenos()).isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ventas", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class))
                .isEqualTo(movimientosPrevios);

        // Aceptación en bordes ±0.01 y HALF_UP
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 1.005,
                                  "precioUnitario": 1.01,
                                  "precioTotal": 1.03
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioTotal").value(1.03));

        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "GRANEL",
                                  "litros": 1.005,
                                  "precioUnitario": 1.01,
                                  "precioTotal": 1.01
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioTotal").value(1.01));

        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "BARRIL",
                                  "capacidadBarrilLitros": 30,
                                  "cantidadBarriles": 2,
                                  "precioUnitario": 85000.00,
                                  "precioTotal": 170000.01
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioTotal").value(170000.01));

        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cervezaId": %d,
                                  "tipoVenta": "BARRIL",
                                  "capacidadBarrilLitros": 30,
                                  "cantidadBarriles": 2,
                                  "precioUnitario": 85000.00,
                                  "precioTotal": 169999.99
                                }
                                """.formatted(ipa.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioTotal").value(169999.99));
    }
}
