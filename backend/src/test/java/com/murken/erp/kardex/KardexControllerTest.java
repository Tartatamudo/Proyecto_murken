package com.murken.erp.kardex;

import com.murken.erp.kardex.dto.KardexMovimientoResponse;
import com.murken.erp.kardex.service.KardexService;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class KardexControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private KardexService kardexService;

    private MockMvc mockMvc;

    private Long maltaId;
    private Long lupuloId;
    private Long ipaId;
    private Long stoutId;
    private Long barrilIpa30Id;
    private Long barrilStout50Id;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        jdbcTemplate.execute("DELETE FROM kardex_movimientos");
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM barriles_stock");
        jdbcTemplate.execute("DELETE FROM cervezas");
        jdbcTemplate.execute("DELETE FROM insumos");

        jdbcTemplate.update(
                "INSERT INTO insumos (nombre, unidad_medida, stock_actual, stock_minimo, activo) VALUES (?, ?, ?, ?, ?)",
                "Malta Pale", "kg", new BigDecimal("50.000"), new BigDecimal("10.000"), true
        );
        jdbcTemplate.update(
                "INSERT INTO insumos (nombre, unidad_medida, stock_actual, stock_minimo, activo) VALUES (?, ?, ?, ?, ?)",
                "Lúpulo Cascade", "g", new BigDecimal("200.000"), new BigDecimal("50.000"), true
        );
        maltaId = jdbcTemplate.queryForObject("SELECT id FROM insumos WHERE nombre = 'Malta Pale'", Long.class);
        lupuloId = jdbcTemplate.queryForObject("SELECT id FROM insumos WHERE nombre = 'Lúpulo Cascade'", Long.class);

        jdbcTemplate.update(
                "INSERT INTO cervezas (nombre, estilo, stock_litros, activo) VALUES (?, ?, ?, ?)",
                "Murken IPA", "IPA", new BigDecimal("120.000"), true
        );
        jdbcTemplate.update(
                "INSERT INTO cervezas (nombre, estilo, stock_litros, activo) VALUES (?, ?, ?, ?)",
                "Murken Stout", "Stout", new BigDecimal("80.000"), true
        );
        ipaId = jdbcTemplate.queryForObject("SELECT id FROM cervezas WHERE nombre = 'Murken IPA'", Long.class);
        stoutId = jdbcTemplate.queryForObject("SELECT id FROM cervezas WHERE nombre = 'Murken Stout'", Long.class);

        jdbcTemplate.update(
                "INSERT INTO barriles_stock (cerveza_id, capacidad_litros, cantidad_llenos) VALUES (?, ?, ?)",
                ipaId, 30, 4
        );
        jdbcTemplate.update(
                "INSERT INTO barriles_stock (cerveza_id, capacidad_litros, cantidad_llenos) VALUES (?, ?, ?)",
                stoutId, 50, 2
        );
        barrilIpa30Id = jdbcTemplate.queryForObject(
                "SELECT id FROM barriles_stock WHERE cerveza_id = ? AND capacidad_litros = 30",
                Long.class,
                ipaId
        );
        barrilStout50Id = jdbcTemplate.queryForObject(
                "SELECT id FROM barriles_stock WHERE cerveza_id = ? AND capacidad_litros = 50",
                Long.class,
                stoutId
        );
    }

    @Test
    void consultarPaginadoOrdenadoPorFechaDescEIdDescProyectaNombresYUnidades() throws Exception {
        Timestamp t1 = Timestamp.from(Instant.parse("2026-11-20T10:00:00Z"));
        Timestamp t2 = Timestamp.from(Instant.parse("2026-11-21T15:00:00Z"));
        Timestamp t3 = Timestamp.from(Instant.parse("2026-11-21T15:00:00Z"));
        Timestamp t4 = Timestamp.from(Instant.parse("2026-11-22T18:30:00Z"));

        insertarMovimiento(t1, "INSUMO", maltaId, null, null, "ENTRADA", "COMPRA", 1L,
                new BigDecimal("50.000"), new BigDecimal("50.000"), "Compra malta");
        insertarMovimiento(t2, "CERVEZA", null, ipaId, null, "SALIDA", "EMBARRILADO", 10L,
                new BigDecimal("60.000"), new BigDecimal("60.000"), "Embarrilado IPA salida");
        insertarMovimiento(t3, "BARRIL", null, null, barrilIpa30Id, "ENTRADA", "EMBARRILADO", 10L,
                new BigDecimal("2.000"), new BigDecimal("2.000"), "Embarrilado IPA entrada");
        insertarMovimiento(t4, "INSUMO", lupuloId, null, null, "SALIDA", "PRODUCCION", 20L,
                new BigDecimal("100.000"), new BigDecimal("200.000"), "Cocción IPA");

        // Página 0 de tamaño 2: debe traer t4 y luego t3 (mismo timestamp que t2, pero id mayor)
        mockMvc.perform(get("/api/kardex").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].itemTipo").value("INSUMO"))
                .andExpect(jsonPath("$.content[0].itemNombre").value("Lúpulo Cascade"))
                .andExpect(jsonPath("$.content[0].unidadMedida").value("g"))
                .andExpect(jsonPath("$.content[0].capacidadBarrilLitros").value(nullValue()))
                .andExpect(jsonPath("$.content[1].itemTipo").value("BARRIL"))
                .andExpect(jsonPath("$.content[1].itemNombre").value("Murken IPA (Barril 30 L)"))
                .andExpect(jsonPath("$.content[1].unidadMedida").value("barril"))
                .andExpect(jsonPath("$.content[1].capacidadBarrilLitros").value(30));

        // Página 1 de tamaño 2: debe traer t2 (CERVEZA) y t1 (INSUMO Malta)
        mockMvc.perform(get("/api/kardex").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].itemTipo").value("CERVEZA"))
                .andExpect(jsonPath("$.content[0].itemNombre").value("Murken IPA"))
                .andExpect(jsonPath("$.content[0].unidadMedida").value("L"))
                .andExpect(jsonPath("$.content[0].capacidadBarrilLitros").value(nullValue()))
                .andExpect(jsonPath("$.content[1].itemNombre").value("Malta Pale"))
                .andExpect(jsonPath("$.content[1].unidadMedida").value("kg"));

        List<KardexMovimientoResponse> recientes = kardexService.listarRecientes(2);
        assertThat(recientes).hasSize(2);
        assertThat(recientes.get(0).itemNombre()).isEqualTo("Lúpulo Cascade");
        assertThat(recientes.get(1).itemNombre()).isEqualTo("Murken IPA (Barril 30 L)");
    }

    @Test
    void consultarConFiltrosCombinadosDevuelveSoloCoincidencias() throws Exception {
        insertarMovimiento(Timestamp.from(Instant.parse("2026-11-10T08:00:00Z")),
                "INSUMO", maltaId, null, null, "ENTRADA", "COMPRA", 1L,
                new BigDecimal("30.000"), new BigDecimal("30.000"), "Compra malta");
        insertarMovimiento(Timestamp.from(Instant.parse("2026-11-15T12:00:00Z")),
                "CERVEZA", null, ipaId, null, "ENTRADA", "PRODUCCION", 2L,
                new BigDecimal("120.000"), new BigDecimal("120.000"), "Producción IPA");
        insertarMovimiento(Timestamp.from(Instant.parse("2026-11-16T23:59:59Z")),
                "BARRIL", null, null, barrilIpa30Id, "ENTRADA", "EMBARRILADO", 3L,
                new BigDecimal("4.000"), new BigDecimal("4.000"), "Embarrilado IPA 30L");
        insertarMovimiento(Timestamp.from(Instant.parse("2026-11-17T14:00:00Z")),
                "BARRIL", null, null, barrilStout50Id, "SALIDA", "VENTA", 4L,
                new BigDecimal("1.000"), new BigDecimal("1.000"), "Venta barril Stout 50L");

        // Filtro por cervezaId de IPA debe incluir tanto CERVEZA a granel como BARRIL de esa cerveza
        mockMvc.perform(get("/api/kardex").param("cervezaId", ipaId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].itemTipo").value("BARRIL"))
                .andExpect(jsonPath("$.content[1].itemTipo").value("CERVEZA"));

        // Filtro por capacidadBarrilLitros=50 + tipoMovimiento=SALIDA + origenTipo=VENTA
        mockMvc.perform(get("/api/kardex")
                        .param("capacidadBarrilLitros", "50")
                        .param("tipoMovimiento", "SALIDA")
                        .param("origenTipo", "VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].itemNombre").value("Murken Stout (Barril 50 L)"));

        // Filtro por insumoId + itemTipo + rango de fechas YYYY-MM-DD (incluye todo el día UTC en hasta)
        mockMvc.perform(get("/api/kardex")
                        .param("itemTipo", "BARRIL")
                        .param("desde", "2026-11-16")
                        .param("hasta", "2026-11-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].origenTipo").value("EMBARRILADO"));

        // Filtro por insumoId específico + rango ISO-8601
        mockMvc.perform(get("/api/kardex")
                        .param("insumoId", maltaId.toString())
                        .param("desde", "2026-11-10T00:00:00Z")
                        .param("hasta", "2026-11-10T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].itemNombre").value("Malta Pale"));
    }

    @Test
    void consultarConFiltrosInvalidosDevuelve400ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/kardex").param("origenTipo", "DESCONOCIDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").exists());

        mockMvc.perform(get("/api/kardex").param("capacidadBarrilLitros", "40"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").exists());

        mockMvc.perform(get("/api/kardex")
                        .param("desde", "2026-11-20")
                        .param("hasta", "2026-11-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/kardex").param("desde", "fecha-mala"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/kardex").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/kardex").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rechazaMetodosNoLecturaCon405MethodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/kardex"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(put("/api/kardex"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(patch("/api/kardex"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(delete("/api/kardex"))
                .andExpect(status().isMethodNotAllowed());
    }

    private void insertarMovimiento(
            Timestamp fecha,
            String itemTipo,
            Long insumoId,
            Long cervezaId,
            Long barrilStockId,
            String tipoMovimiento,
            String origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO kardex_movimientos
                (fecha, item_tipo, insumo_id, cerveza_id, barril_stock_id, tipo_movimiento, origen_tipo, origen_id, cantidad, saldo_resultante, descripcion)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                fecha, itemTipo, insumoId, cervezaId, barrilStockId, tipoMovimiento, origenTipo, origenId,
                cantidad, saldoResultante, descripcion
        );
    }
}
