package com.murken.erp.recetas;

import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.recetas.domain.Receta;
import com.murken.erp.recetas.domain.RecetaInsumo;
import com.murken.erp.recetas.repository.RecetaRepository;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class RecetaRepositoryTest {

    @Autowired
    private RecetaRepository recetaRepository;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private CervezaResponse ipa;
    private CervezaResponse stout;
    private InsumoResponse malta;
    private InsumoResponse lupulo;
    private InsumoResponse levadura;

    @BeforeEach
    void setUp() {
        limpiarTablas();
        ipa = cervezaService.crear(new CervezaRequest("Murken IPA", "IPA"));
        stout = cervezaService.crear(new CervezaRequest("Murken Stout", "Stout"));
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
    void entityGraphCargaIngredientesEnUnaSolaConsultaSinNPlusOne() {
        Map<Long, BigDecimal> insumosIpa = new LinkedHashMap<>();
        insumosIpa.put(malta.id(), new BigDecimal("25.000"));
        insumosIpa.put(lupulo.id(), new BigDecimal("150.000"));
        recetaRepository.saveAndFlush(new Receta("Receta IPA Base", ipa.id(), new BigDecimal("100.000"), insumosIpa));

        Map<Long, BigDecimal> insumosStout = new LinkedHashMap<>();
        insumosStout.put(malta.id(), new BigDecimal("30.000"));
        insumosStout.put(levadura.id(), new BigDecimal("2.000"));
        Receta recetaStout = recetaRepository.saveAndFlush(
                new Receta("Receta Stout Base", stout.id(), new BigDecimal("120.000"), insumosStout)
        );

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        List<Receta> todas = recetaRepository.findAllByOrderByNombreAsc();
        assertThat(todas).hasSize(2);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);

        // Acceso a ingredientes fuera de transacción activa demuestra carga eager vía @EntityGraph
        for (Receta receta : todas) {
            assertThat(Hibernate.isInitialized(receta.getInsumos())).isTrue();
            assertThat(receta.getInsumos()).hasSize(2);
        }
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);

        statistics.clear();
        Receta cargada = recetaRepository.findWithInsumosById(recetaStout.getId()).orElseThrow();
        assertThat(Hibernate.isInitialized(cargada.getInsumos())).isTrue();
        assertThat(cargada.getInsumos())
                .extracting(RecetaInsumo::getInsumoId)
                .containsExactlyInAnyOrder(malta.id(), levadura.id());
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);
    }

    @Test
    void filtrosActivaCervezaIdYVerificacionDeDuplicados() {
        Receta r1 = new Receta(
                "Alpha IPA",
                ipa.id(),
                new BigDecimal("100.000"),
                Map.of(malta.id(), new BigDecimal("20.000"))
        );
        Receta r2 = new Receta(
                "Beta IPA Inactiva",
                ipa.id(),
                new BigDecimal("80.000"),
                Map.of(lupulo.id(), new BigDecimal("90.000"))
        );
        r2.cambiarEstado(false);
        Receta r3 = new Receta(
                "Gamma Stout",
                stout.id(),
                new BigDecimal("110.000"),
                Map.of(malta.id(), new BigDecimal("25.000"), levadura.id(), new BigDecimal("3.000"))
        );

        r1 = recetaRepository.saveAndFlush(r1);
        r2 = recetaRepository.saveAndFlush(r2);
        r3 = recetaRepository.saveAndFlush(r3);

        assertThat(recetaRepository.findByActivaOrderByNombreAsc(true))
                .extracting(Receta::getNombre)
                .containsExactly("Alpha IPA", "Gamma Stout");

        assertThat(recetaRepository.findByActivaOrderByNombreAsc(false))
                .extracting(Receta::getNombre)
                .containsExactly("Beta IPA Inactiva");

        assertThat(recetaRepository.findByCervezaIdOrderByNombreAsc(ipa.id()))
                .extracting(Receta::getNombre)
                .containsExactly("Alpha IPA", "Beta IPA Inactiva");

        List<Receta> activasIpa = recetaRepository.findByActivaAndCervezaIdOrderByNombreAsc(true, ipa.id());
        assertThat(activasIpa).hasSize(1);
        assertThat(activasIpa.get(0).getNombre()).isEqualTo("Alpha IPA");
        assertThat(Hibernate.isInitialized(activasIpa.get(0).getInsumos())).isTrue();

        assertThat(recetaRepository.existsByNombreIgnoreCase("alpha ipa")).isTrue();
        assertThat(recetaRepository.existsByNombreIgnoreCaseAndIdNot("alpha ipa", r1.getId())).isFalse();
        assertThat(recetaRepository.existsByNombreIgnoreCaseAndIdNot("alpha ipa", r3.getId())).isTrue();
    }
}
