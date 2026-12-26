package com.murken.erp.shared;

import com.murken.erp.alertas.domain.AlertaStock;
import com.murken.erp.alertas.domain.EstadoAlerta;
import com.murken.erp.alertas.repository.AlertaRepository;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.service.CompraService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.domain.UnidadMedidaInmutableException;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.produccion.dto.PrevisualizacionProduccionResponse;
import com.murken.erp.produccion.service.ProduccionService;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.service.StockService;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.service.VentaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class HardeningEtapa1Test {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private InsumoService insumoService;
    @Autowired
    private CervezaService cervezaService;
    @Autowired
    private CompraService compraService;
    @Autowired
    private RecetaService recetaService;
    @Autowired
    private ProduccionService produccionService;
    @Autowired
    private BarrilService barrilService;
    @Autowired
    private VentaService ventaService;
    @Autowired
    private StockService stockService;
    @Autowired
    private AlertaRepository alertaRepository;

    @Test
    void caseInsensitiveUniqueIndexRejectsDuplicateNamesAtDatabaseLevel() {
        insumoService.crear(new InsumoRequest("Malta Base H1", UnidadMedida.KG, new BigDecimal("5.000")));
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO insumos (nombre, unidad_medida, stock_actual, stock_minimo, activo) VALUES (?, 'kg', 0, 0, true)",
                "malta base h1"
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unidadMedidaCannotChangeWhenInsumoHasStockOrUsage() {
        InsumoResponse insumo = insumoService.crear(
                new InsumoRequest("Lúpulo Inmutable", UnidadMedida.G, BigDecimal.ZERO)
        );
        // Sin stock ni uso -> permite cambiar
        insumo = insumoService.actualizar(
                insumo.id(),
                new InsumoRequest("Lúpulo Inmutable", UnidadMedida.KG, BigDecimal.ZERO)
        );
        assertThat(insumo.unidadMedida()).isEqualTo(UnidadMedida.KG);

        compraService.registrar(new CompraRequest(
                insumo.id(),
                new BigDecimal("10.000"),
                new BigDecimal("100.00"),
                new BigDecimal("1000.00"),
                null
        ));

        Long insumoId = insumo.id();
        assertThatThrownBy(() -> insumoService.actualizar(
                insumoId,
                new InsumoRequest("Lúpulo Inmutable", UnidadMedida.G, BigDecimal.ZERO)
        )).isInstanceOf(UnidadMedidaInmutableException.class);
    }

    @Test
    void alertaResolverPreservesOriginalSnapshotAndDeactivatingInsumoResolvesAlert() {
        InsumoResponse insumo = insumoService.crear(
                new InsumoRequest("Levadura Snapshot", UnidadMedida.UNIDAD, new BigDecimal("5.000"))
        );
        AlertaStock alerta = alertaRepository.findByActivaInsumoId(insumo.id()).orElseThrow();
        assertThat(alerta.getStockActualMomento()).isEqualByComparingTo("0.000");
        assertThat(alerta.getStockMinimoMomento()).isEqualByComparingTo("5.000");

        // Subir stock sobre mínimo -> resuelve conservando snapshot original (0.000 / 5.000)
        compraService.registrar(new CompraRequest(
                insumo.id(),
                new BigDecimal("10.000"),
                new BigDecimal("50.00"),
                new BigDecimal("500.00"),
                null
        ));
        AlertaStock resuelta = alertaRepository.findById(alerta.getId()).orElseThrow();
        assertThat(resuelta.getEstado()).isEqualTo(EstadoAlerta.RESUELTA);
        assertThat(resuelta.getStockActualMomento()).isEqualByComparingTo("0.000");
        assertThat(resuelta.getStockMinimoMomento()).isEqualByComparingTo("5.000");

        // Alerta directa con resolver(now) también preserva snapshot
        AlertaStock directa = AlertaStock.crearActiva(
                insumo.id(),
                new BigDecimal("2.000"),
                new BigDecimal("8.000")
        );
        directa.resolver(new BigDecimal("15.000"), new BigDecimal("8.000"), OffsetDateTime.now(ZoneOffset.UTC));
        assertThat(directa.getStockActualMomento()).isEqualByComparingTo("2.000");
        assertThat(directa.getStockMinimoMomento()).isEqualByComparingTo("8.000");

        // Desactivar insumo con alerta activa la resuelve
        InsumoResponse insumo2 = insumoService.crear(
                new InsumoRequest("Adjunto Inactivo", UnidadMedida.KG, new BigDecimal("10.000"))
        );
        assertThat(alertaRepository.findByActivaInsumoId(insumo2.id())).isPresent();
        insumoService.cambiarEstado(insumo2.id(), false);
        assertThat(alertaRepository.findByActivaInsumoId(insumo2.id())).isEmpty();
    }

    @Test
    void previsualizarReportsCannotPrepareWhenCervezaIsInactive() {
        InsumoResponse insumo = insumoService.crear(
                new InsumoRequest("Malta Prev", UnidadMedida.KG, BigDecimal.ZERO)
        );
        compraService.registrar(new CompraRequest(
                insumo.id(),
                new BigDecimal("20.000"),
                new BigDecimal("10.00"),
                new BigDecimal("200.00"),
                null
        ));
        CervezaResponse cerveza = cervezaService.crear(new CervezaRequest("Cerveza Prev", "Ale"));
        RecetaResponse receta = recetaService.crear(new RecetaRequest(
                "Receta Prev",
                cerveza.id(),
                new BigDecimal("50.000"),
                List.of(new RecetaInsumoRequest(insumo.id(), new BigDecimal("5.000")))
        ));
        cervezaService.cambiarEstado(cerveza.id(), false);

        PrevisualizacionProduccionResponse prev = produccionService.previsualizar(receta.id());
        assertThat(prev.puedePreparar()).isFalse();
    }

    @Test
    void ventaBarrilRejectsLitrosAndStockPropagatesSoloActivosToBarriles() {
        CervezaResponse cerveza = cervezaService.crear(new CervezaRequest("Cerveza Barril H1", "IPA"));
        cervezaService.aumentarStockLitros(cerveza.id(), new BigDecimal("100.000"));
        EmbarriladoResponse emb = barrilService.embarrilar(
                new EmbarrilarRequest(cerveza.id(), CapacidadBarril.L20, 2, null)
        );
        assertThat(barrilService.obtenerEmbarriladoPorId(emb.id()).id()).isEqualTo(emb.id());

        // BARRIL con litros != null -> IllegalArgumentException (400)
        assertThatThrownBy(() -> ventaService.registrar(new VentaRequest(
                cerveza.id(),
                TipoVenta.BARRIL,
                new BigDecimal("20.000"),
                20,
                1,
                new BigDecimal("100.00"),
                new BigDecimal("100.00"),
                null
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("litros");

        // Desactivar cerveza -> soloActivos=true excluye sus barriles en StockService
        cervezaService.cambiarEstado(cerveza.id(), false);
        StockGlobalResponse stockActivos = stockService.obtenerStockGlobal(null, true, null, null, null);
        assertThat(stockActivos.barriles())
                .noneMatch(b -> b.cervezaId().equals(cerveza.id()));
    }

    @Test
    void embarrilarGetByIdAndMaxValidationWorkOverHttp() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        CervezaResponse cerveza = cervezaService.crear(new CervezaRequest("Cerveza HTTP H1", "Lager"));
        cervezaService.aumentarStockLitros(cerveza.id(), new BigDecimal("100.000"));
        EmbarriladoResponse emb = barrilService.embarrilar(
                new EmbarrilarRequest(cerveza.id(), CapacidadBarril.L20, 1, null)
        );

        mockMvc.perform(get("/api/barriles/embarrilados/" + emb.id())
                        .with(httpBasic("test-admin", "test-pass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(emb.id()));

        mockMvc.perform(get("/api/barriles/embarrilados/999999")
                        .with(httpBasic("test-admin", "test-pass")))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/barriles/embarrilar")
                        .with(httpBasic("test-admin", "test-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cervezaId":%d,"capacidadLitros":20,"cantidadBarriles":10001}
                                """.formatted(cerveza.id())))
                .andExpect(status().isBadRequest());
    }
}
