package com.murken.erp.alertas;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AlertaControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InsumoService insumoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.execute("DELETE FROM alertas_stock");
        jdbcTemplate.execute("DELETE FROM insumos");
    }

    @Test
    void cicloDeVidaCompletoDeAlertasIntegradoConInsumoService() throws Exception {
        // 1. Crear insumo con stockMinimo = 10 -> stockActual 0 <= 10 -> alerta ACTIVA
        InsumoResponse creado = insumoService.crear(
                new InsumoRequest("Malta Pale Ale", UnidadMedida.KG, new BigDecimal("10.000"))
        );

        mockMvc.perform(get("/api/alertas").param("estado", "ACTIVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].insumoId").value(creado.id()))
                .andExpect(jsonPath("$[0].insumoNombre").value("Malta Pale Ale"))
                .andExpect(jsonPath("$[0].unidadMedida").value("kg"))
                .andExpect(jsonPath("$[0].insumoActivo").value(true))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[0].stockActualMomento").value(0.0))
                .andExpect(jsonPath("$[0].stockMinimoMomento").value(10.0))
                .andExpect(jsonPath("$[0].stockActual").value(0.0))
                .andExpect(jsonPath("$[0].stockMinimo").value(10.0))
                .andExpect(jsonPath("$[0].creadaEn").value(notNullValue()))
                .andExpect(jsonPath("$[0].resueltaEn").value(nullValue()));

        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));

        // 2. Editar stockMinimo = 20 -> 0 <= 20 -> sigue existiendo 1 alerta ACTIVA con snapshot actualizado
        insumoService.actualizar(
                creado.id(),
                new InsumoRequest("Malta Pale Ale", UnidadMedida.KG, new BigDecimal("20.000"))
        );

        mockMvc.perform(get("/api/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].stockMinimoMomento").value(20.0))
                .andExpect(jsonPath("$[0].stockActualMomento").value(0.0));

        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));

        // 3. Aumentar stock a 25 -> 25 > 20 -> alerta pasa a RESUELTA
        insumoService.aumentarStock(creado.id(), new BigDecimal("25.000"));

        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(0));

        mockMvc.perform(get("/api/alertas").param("estado", "ACTIVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/alertas").param("estado", "RESUELTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].estado").value("RESUELTA"))
                .andExpect(jsonPath("$[0].resueltaEn").value(notNullValue()))
                .andExpect(jsonPath("$[0].stockActualMomento").value(25.0))
                .andExpect(jsonPath("$[0].stockMinimoMomento").value(20.0));

        mockMvc.perform(get("/api/alertas").param("estado", "TODAS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 4. Descontar 5 -> stock 20 <= 20 -> nueva alerta ACTIVA preservando la RESUELTA
        insumoService.descontarStock(creado.id(), new BigDecimal("5.000"));

        mockMvc.perform(get("/api/alertas/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivas").value(1));

        mockMvc.perform(get("/api/alertas").param("estado", "ACTIVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[0].stockActualMomento").value(20.0))
                .andExpect(jsonPath("$[0].stockMinimoMomento").value(20.0))
                .andExpect(jsonPath("$[0].resueltaEn").value(nullValue()));

        mockMvc.perform(get("/api/alertas").param("estado", "RESUELTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].estado").value("RESUELTA"));

        mockMvc.perform(get("/api/alertas").param("estado", "TODAS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"))
                .andExpect(jsonPath("$[1].estado").value("RESUELTA"));
    }

    @Test
    void parametroEstadoInvalidoDevuelve400YMetodosMutadoresDevuelven405() throws Exception {
        mockMvc.perform(get("/api/alertas").param("estado", "INVALIDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Parámetro inválido"));

        mockMvc.perform(post("/api/alertas"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(put("/api/alertas"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(patch("/api/alertas"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(delete("/api/alertas"))
                .andExpect(status().isMethodNotAllowed());
    }
}
