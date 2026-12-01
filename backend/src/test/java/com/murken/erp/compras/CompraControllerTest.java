package com.murken.erp.compras;

import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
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
class CompraControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InsumoService insumoService;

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
        jdbcTemplate.execute("DELETE FROM compras");
        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    @Test
    void registrarCompraAumentaStockGeneraKardexYResuelveAlerta() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("10.000"))
        );

        // Nace con stock 0 <= 10 -> alerta ACTIVA
        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));

        String body = """
                {
                  "insumoId": %d,
                  "cantidad": 25.500,
                  "costoUnitario": 1200.00,
                  "costoTotal": 30600.00,
                  "observacion": "  Compra saco 25.5 kg  "
                }
                """.formatted(malta.id());

        MvcResult postResult = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/compras/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.insumoId").value(malta.id()))
                .andExpect(jsonPath("$.insumoNombre").value("Malta Pale"))
                .andExpect(jsonPath("$.unidadMedida").value("kg"))
                .andExpect(jsonPath("$.cantidad").value(25.5))
                .andExpect(jsonPath("$.costoUnitario").value(1200.0))
                .andExpect(jsonPath("$.costoTotal").value(30600.0))
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.observacion").value("Compra saco 25.5 kg"))
                .andExpect(jsonPath("$.stockResultante").value(25.5))
                .andExpect(jsonPath("$.anuladaEn").value(nullValue()))
                .andExpect(jsonPath("$.motivoAnulacion").value(nullValue()))
                .andReturn();

        JsonNode creada = objectMapper.readTree(postResult.getResponse().getContentAsString());
        long compraId = creada.get("id").asLong();

        // Verificar stock actualizado del insumo
        mockMvc.perform(get("/api/insumos/{id}", malta.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockActual").value(25.5))
                .andExpect(jsonPath("$.enAlerta").value(false));

        // Verificar movimiento ENTRADA/COMPRA en Kardex
        mockMvc.perform(get("/api/kardex").param("insumoId", malta.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("COMPRA"))
                .andExpect(jsonPath("$.content[0].origenId").value(compraId))
                .andExpect(jsonPath("$.content[0].cantidad").value(25.5))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(25.5));

        // Verificar alerta resuelta
        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(0));
    }

    @Test
    void listarYConsultarDetalleConFiltrosYOrdenDescendente() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pale", UnidadMedida.KG, new BigDecimal("5.000"))
        );
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Cascade", UnidadMedida.G, new BigDecimal("50.000"))
        );

        String compraMaltaBody = """
                {
                  "insumoId": %d,
                  "cantidad": 15.000,
                  "costoUnitario": 1000.00,
                  "costoTotal": 15000.00
                }
                """.formatted(malta.id());

        String compraLupuloBody = """
                {
                  "insumoId": %d,
                  "cantidad": 100.000,
                  "costoUnitario": 20.00,
                  "costoTotal": 2000.00
                }
                """.formatted(lupulo.id());

        MvcResult res1 = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraMaltaBody))
                .andExpect(status().isCreated())
                .andReturn();
        long compraMaltaId = objectMapper.readTree(res1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult res2 = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraLupuloBody))
                .andExpect(status().isCreated())
                .andReturn();
        long compraLupuloId = objectMapper.readTree(res2.getResponse().getContentAsString()).get("id").asLong();

        // Ajustar fechas para probar filtros de rango deterministas
        jdbcTemplate.update(
                "UPDATE compras SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-10T10:00:00Z")),
                compraMaltaId
        );
        jdbcTemplate.update(
                "UPDATE compras SET fecha = ? WHERE id = ?",
                Timestamp.from(Instant.parse("2026-11-20T14:30:00Z")),
                compraLupuloId
        );

        // Anular compra de lúpulo
        mockMvc.perform(post("/api/compras/{id}/anular", compraLupuloId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Factura errónea\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        // Sin filtros: orden fecha DESC
        mockMvc.perform(get("/api/compras"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(compraLupuloId))
                .andExpect(jsonPath("$[1].id").value(compraMaltaId));

        // Filtro por insumoId + estado + rango YYYY-MM-DD
        mockMvc.perform(get("/api/compras")
                        .param("insumoId", malta.id().toString())
                        .param("estado", "ACTIVA")
                        .param("desde", "2026-11-10")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(compraMaltaId))
                .andExpect(jsonPath("$[0].insumoNombre").value("Malta Pale"))
                .andExpect(jsonPath("$[0].unidadMedida").value("kg"));

        // Filtro por estado ANULADA + rango ISO-8601
        mockMvc.perform(get("/api/compras")
                        .param("estado", "ANULADA")
                        .param("desde", "2026-11-20T00:00:00Z")
                        .param("hasta", "2026-11-20T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(compraLupuloId))
                .andExpect(jsonPath("$[0].motivoAnulacion").value("Factura errónea"));

        // Detalle por ID existente y no existente
        mockMvc.perform(get("/api/compras/{id}", compraLupuloId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(compraLupuloId))
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.anuladaEn").value(notNullValue()));

        mockMvc.perform(get("/api/compras/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Compra no encontrada"));
    }

    @Test
    void anularCompraRevierteStockRegistraSalidaEnKardexReactivaAlertaYRechazaSegundaAnulacion() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Pilsen", UnidadMedida.KG, new BigDecimal("10.000"))
        );

        String body = """
                {
                  "insumoId": %d,
                  "cantidad": 20.000,
                  "costoUnitario": 950.00,
                  "costoTotal": 19000.00
                }
                """.formatted(malta.id());

        MvcResult postResult = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long compraId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(0));

        // Primera anulación -> 200 OK
        mockMvc.perform(post("/api/compras/{id}/anular", compraId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Compra duplicada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(compraId))
                .andExpect(jsonPath("$.estado").value("ANULADA"))
                .andExpect(jsonPath("$.motivoAnulacion").value("Compra duplicada"))
                .andExpect(jsonPath("$.anuladaEn").value(notNullValue()))
                .andExpect(jsonPath("$.stockResultante").value(0.0));

        // Stock vuelto a 0
        mockMvc.perform(get("/api/insumos/{id}", malta.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockActual").value(0.0))
                .andExpect(jsonPath("$.enAlerta").value(true));

        // Kardex tiene SALIDA / ANULACION_COMPRA y ENTRADA / COMPRA
        mockMvc.perform(get("/api/kardex").param("insumoId", malta.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].tipoMovimiento").value("SALIDA"))
                .andExpect(jsonPath("$.content[0].origenTipo").value("ANULACION_COMPRA"))
                .andExpect(jsonPath("$.content[0].origenId").value(compraId))
                .andExpect(jsonPath("$.content[0].saldoResultante").value(0.0))
                .andExpect(jsonPath("$.content[1].tipoMovimiento").value("ENTRADA"))
                .andExpect(jsonPath("$.content[1].origenTipo").value("COMPRA"));

        // Alerta reactivada
        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));

        // Segunda anulación -> 409 Conflict
        mockMvc.perform(post("/api/compras/{id}/anular", compraId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Reintento\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Compra ya anulada"));
    }

    @Test
    void rechazaAnulacionCon409CuandoParteDelStockFueConsumidoSinAlterarCompraStockNiKardex() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Munich", UnidadMedida.KG, new BigDecimal("5.000"))
        );

        String body = """
                {
                  "insumoId": %d,
                  "cantidad": 30.000,
                  "costoUnitario": 1100.00,
                  "costoTotal": 33000.00
                }
                """.formatted(malta.id());

        MvcResult postResult = mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long compraId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asLong();

        // Consumir parte del stock (simula uso en producción) -> quedan 20 kg (< 30 kg comprados)
        insumoService.descontarStock(malta.id(), new BigDecimal("10.000"));

        mockMvc.perform(post("/api/compras/{id}/anular", compraId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Intento tras consumo\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Stock insuficiente"))
                .andExpect(jsonPath("$.stockActual").value(20.0))
                .andExpect(jsonPath("$.cantidadSolicitada").value(30.0));

        // La compra permanece ACTIVA
        mockMvc.perform(get("/api/compras/{id}", compraId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.anuladaEn").value(nullValue()));

        // Stock intacto en 20 kg
        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("20.000");

        // Kardex solo contiene el movimiento original de COMPRA (ninguna ANULACION_COMPRA)
        mockMvc.perform(get("/api/kardex").param("insumoId", malta.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].origenTipo").value("COMPRA"));
    }

    @Test
    void rechazaErroresDeValidacion400InsumoInexistente404EInsumoInactivo409() throws Exception {
        InsumoResponse activo = insumoService.crear(
                new InsumoRequest("Levadura US-05", UnidadMedida.UNIDAD, new BigDecimal("5.000"))
        );
        InsumoResponse inactivo = insumoService.crear(
                new InsumoRequest("Azúcar Descontinuada", UnidadMedida.KG, new BigDecimal("2.000"))
        );
        insumoService.cambiarEstado(inactivo.id(), false);

        // Cantidad <= 0 -> 400
        String cantidadCero = """
                {
                  "insumoId": %d,
                  "cantidad": 0,
                  "costoUnitario": 100.00,
                  "costoTotal": 0.00
                }
                """.formatted(activo.id());
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cantidadCero))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.cantidad").exists());

        // Costos negativos -> 400
        String costosNegativos = """
                {
                  "insumoId": %d,
                  "cantidad": 5.000,
                  "costoUnitario": -1.00,
                  "costoTotal": -5.00
                }
                """.formatted(activo.id());
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(costosNegativos))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.costoUnitario").exists())
                .andExpect(jsonPath("$.errors.costoTotal").exists());

        // JSON inválido -> 400
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"insumoId\": \"no-numero\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Filtros inválidos en GET -> 400
        mockMvc.perform(get("/api/compras").param("estado", "DESCONOCIDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/compras").param("desde", "fecha-mala"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/compras").param("desde", "2026-11-20").param("hasta", "2026-11-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Insumo inexistente -> 404
        String insumoInexistente = """
                {
                  "insumoId": 99999,
                  "cantidad": 5.000,
                  "costoUnitario": 100.00,
                  "costoTotal": 500.00
                }
                """;
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(insumoInexistente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Insumo no encontrado"));

        // Insumo inactivo -> 409
        String insumoInactivo = """
                {
                  "insumoId": %d,
                  "cantidad": 5.000,
                  "costoUnitario": 100.00,
                  "costoTotal": 500.00
                }
                """.formatted(inactivo.id());
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(insumoInactivo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Insumo inactivo"));

        // Anular compra con motivo vacío -> 400, y compra inexistente -> 404
        mockMvc.perform(post("/api/compras/{id}/anular", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.motivo").exists());

        mockMvc.perform(post("/api/compras/{id}/anular", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"No existe\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Compra no encontrada"));
    }

    @Test
    void rechazaCostoTotalInconsistenteCon400SinModificarStockNiKardexYAceptaToleranciaYHalfUp() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Costo Test", UnidadMedida.KG, new BigDecimal("5.000"))
        );

        // Discrepancia evidente: 10.000 * 1200.00 = 12000.00 != 1.00
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "insumoId": %d,
                                  "cantidad": 10.000,
                                  "costoUnitario": 1200.00,
                                  "costoTotal": 1.00
                                }
                                """.formatted(malta.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errors.costoTotal").exists());

        // Límites ±0.02 rechazados (1.005 * 1.01 = 1.01505 -> 1.02)
        for (String totalInvalido : new String[]{"1.04", "1.00"}) {
            mockMvc.perform(post("/api/compras")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "insumoId": %d,
                                      "cantidad": 1.005,
                                      "costoUnitario": 1.01,
                                      "costoTotal": %s
                                    }
                                    """.formatted(malta.id(), totalInvalido)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors.costoTotal").exists());
        }

        // Verificar que no se modificó stock ni se registró compra o movimiento en Kardex
        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("0.000");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM compras", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kardex_movimientos", Integer.class)).isZero();

        // Acepta bordes de tolerancia ±0.01 y redondeo HALF_UP
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "insumoId": %d,
                                  "cantidad": 1.005,
                                  "costoUnitario": 1.01,
                                  "costoTotal": 1.03
                                }
                                """.formatted(malta.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.costoTotal").value(1.03));

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "insumoId": %d,
                                  "cantidad": 1.005,
                                  "costoUnitario": 1.01,
                                  "costoTotal": 1.01
                                }
                                """.formatted(malta.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.costoTotal").value(1.01));

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "insumoId": %d,
                                  "cantidad": 0.335,
                                  "costoUnitario": 10.00,
                                  "costoTotal": 3.35
                                }
                                """.formatted(malta.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.costoTotal").value(3.35));

        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("2.345");
    }
}
