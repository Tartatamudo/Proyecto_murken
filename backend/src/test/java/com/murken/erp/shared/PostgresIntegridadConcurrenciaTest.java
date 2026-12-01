package com.murken.erp.shared;

import com.murken.erp.alertas.dto.FiltroEstadoAlerta;
import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.EmbarriladoYaAnuladoException;
import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.barriles.dto.AnularEmbarriladoRequest;
import com.murken.erp.barriles.dto.EmbarriladoResponse;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.compras.domain.CompraYaAnuladaException;
import com.murken.erp.compras.dto.AnularCompraRequest;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.dto.CompraResponse;
import com.murken.erp.compras.service.CompraService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.produccion.domain.InsumosInsuficientesException;
import com.murken.erp.produccion.dto.PrepararProduccionRequest;
import com.murken.erp.produccion.service.ProduccionService;
import com.murken.erp.recetas.dto.RecetaInsumoRequest;
import com.murken.erp.recetas.dto.RecetaRequest;
import com.murken.erp.recetas.dto.RecetaResponse;
import com.murken.erp.recetas.service.RecetaService;
import com.murken.erp.ventas.domain.TipoVenta;
import com.murken.erp.ventas.domain.VentaYaAnuladaException;
import com.murken.erp.ventas.dto.AnularVentaRequest;
import com.murken.erp.ventas.dto.VentaRequest;
import com.murken.erp.ventas.dto.VentaResponse;
import com.murken.erp.ventas.service.VentaService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("postgres-integration")
@SpringBootTest
class PostgresIntegridadConcurrenciaTest extends PostgresIntegrationSupport {

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private CervezaService cervezaService;

    @Autowired
    private CompraService compraService;

    @Autowired
    private VentaService ventaService;

    @Autowired
    private RecetaService recetaService;

    @Autowired
    private ProduccionService produccionService;

    @Autowired
    private BarrilService barrilService;

    @Autowired
    private AlertaService alertaService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void chkAlertasEstadoRechazaActivaNulaYDobleActivaYPermiteResuelta() {
        jdbcTemplate.update(
                "INSERT INTO insumos (nombre, unidad_medida, stock_actual, stock_minimo, activo) VALUES (?, 'kg', ?, ?, TRUE)",
                "Malta Check PG",
                new BigDecimal("0.000"),
                new BigDecimal("10.000")
        );
        Long insumoId = jdbcTemplate.queryForObject(
                "SELECT id FROM insumos WHERE nombre = ?",
                Long.class,
                "Malta Check PG"
        );

        // 1. ACTIVA con activa_insumo_id = NULL rechazada por chk_alertas_estado
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO alertas_stock (insumo_id, estado, activa_insumo_id, stock_actual_momento, stock_minimo_momento, resuelta_en) VALUES (?, 'ACTIVA', NULL, 0.000, 10.000, NULL)",
                insumoId
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 2. Primera alerta ACTIVA válida permitida
        jdbcTemplate.update(
                "INSERT INTO alertas_stock (insumo_id, estado, activa_insumo_id, stock_actual_momento, stock_minimo_momento, resuelta_en) VALUES (?, 'ACTIVA', ?, 0.000, 10.000, NULL)",
                insumoId,
                insumoId
        );

        // 3. Segunda alerta ACTIVA para el mismo insumo rechazada por UNIQUE(activa_insumo_id)
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO alertas_stock (insumo_id, estado, activa_insumo_id, stock_actual_momento, stock_minimo_momento, resuelta_en) VALUES (?, 'ACTIVA', ?, 0.000, 10.000, NULL)",
                insumoId,
                insumoId
        )).isInstanceOf(DataIntegrityViolationException.class);

        // 4. Inserción RESUELTA válida permitida
        int inserted = jdbcTemplate.update(
                "INSERT INTO alertas_stock (insumo_id, estado, activa_insumo_id, stock_actual_momento, stock_minimo_momento, resuelta_en) VALUES (?, 'RESUELTA', NULL, 15.000, 10.000, CURRENT_TIMESTAMP)",
                insumoId
        );
        assertThat(inserted).isEqualTo(1);
    }

    @Test
    void insumoEdicionConcurrenteSerializaConForUpdateYNoPierdeStock() throws Exception {
        InsumoResponse creado = insumoService.crear(
                new InsumoRequest("Malta Base PG", UnidadMedida.KG, new BigDecimal("10.000"))
        );

        CountDownLatch lockAcquired = new CountDownLatch(1);
        CountDownLatch aboutToUpdate = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        AtomicBoolean updateFinished = new AtomicBoolean(false);

        TransactionTemplate requiresNewTx = new TransactionTemplate(transactionManager);
        requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> stockFuture = executor.submit(() -> {
                requiresNewTx.executeWithoutResult(status -> {
                    insumoService.aumentarStock(creado.id(), new BigDecimal("50.000"));
                    lockAcquired.countDown();
                    try {
                        assertThat(releaseLock.await(10, TimeUnit.SECONDS)).isTrue();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                });
            });

            Future<InsumoResponse> updateFuture = executor.submit(() -> {
                assertThat(lockAcquired.await(10, TimeUnit.SECONDS)).isTrue();
                aboutToUpdate.countDown();
                InsumoResponse resp = insumoService.actualizar(
                        creado.id(),
                        new InsumoRequest("Malta Base Editada", UnidadMedida.KG, new BigDecimal("30.000"))
                );
                updateFinished.set(true);
                return resp;
            });

            assertThat(aboutToUpdate.await(10, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(250);
            assertThat(updateFinished.get()).isFalse();
            assertThat(updateFuture.isDone()).isFalse();

            releaseLock.countDown();
            stockFuture.get(10, TimeUnit.SECONDS);
            InsumoResponse updated = updateFuture.get(10, TimeUnit.SECONDS);

            assertThat(updated.nombre()).isEqualTo("Malta Base Editada");
            assertThat(updated.stockMinimo()).isEqualByComparingTo("30.000");
            assertThat(updated.stockActual()).isEqualByComparingTo("50.000");
        }

        InsumoResponse finalState = insumoService.obtenerPorId(creado.id());
        assertThat(finalState.stockActual()).isEqualByComparingTo("50.000");
        assertThat(finalState.stockMinimo()).isEqualByComparingTo("30.000");
        assertThat(finalState.enAlerta()).isFalse();
        assertThat(alertaService.contarActivas()).isZero();
        assertThat(alertaService.listarPorEstado(FiltroEstadoAlerta.RESUELTA)).hasSize(1);
    }

    @Test
    void insumoDiezComprasDiezEdicionesParalelasConservanStockYKardexExactos() throws Exception {
        InsumoResponse insumo = insumoService.crear(
                new InsumoRequest("Malta Paralela", UnidadMedida.KG, new BigDecimal("5.000"))
        );

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tasks.add(() -> {
                compraService.registrar(new CompraRequest(
                        insumo.id(),
                        new BigDecimal("10.000"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("10000.00"),
                        "Compra paralela"
                ));
                return null;
            });
        }
        for (int i = 0; i < 10; i++) {
            final int idx = i;
            tasks.add(() -> {
                if (idx % 2 == 0) {
                    insumoService.actualizar(
                            insumo.id(),
                            new InsumoRequest("Malta Paralela", UnidadMedida.KG, new BigDecimal("5.000"))
                    );
                } else {
                    insumoService.cambiarEstado(insumo.id(), true);
                }
                return null;
            });
        }

        List<Throwable> errors = ejecutarSimultaneo(tasks);
        assertThat(errors).isEmpty();

        InsumoResponse resultado = insumoService.obtenerPorId(insumo.id());
        assertThat(resultado.stockActual()).isEqualByComparingTo("100.000");

        BigDecimal sumaKardex = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(cantidad), 0) FROM kardex_movimientos WHERE insumo_id = ? AND tipo_movimiento = 'ENTRADA'",
                BigDecimal.class,
                insumo.id()
        );
        assertThat(sumaKardex).isEqualByComparingTo("100.000");
    }

    @Test
    void cervezaEdicionConcurrenteSerializaConForUpdateYNoPierdeLitros() throws Exception {
        CervezaResponse creada = cervezaService.crear(new CervezaRequest("Murken IPA PG", "IPA"));
        cervezaService.aumentarStockLitros(creada.id(), new BigDecimal("100.000"));

        CountDownLatch lockAcquired = new CountDownLatch(1);
        CountDownLatch aboutToUpdate = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        AtomicBoolean updateFinished = new AtomicBoolean(false);

        TransactionTemplate requiresNewTx = new TransactionTemplate(transactionManager);
        requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> stockFuture = executor.submit(() -> {
                requiresNewTx.executeWithoutResult(status -> {
                    cervezaService.descontarStockLitros(creada.id(), new BigDecimal("30.000"));
                    lockAcquired.countDown();
                    try {
                        assertThat(releaseLock.await(10, TimeUnit.SECONDS)).isTrue();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                });
            });

            Future<CervezaResponse> updateFuture = executor.submit(() -> {
                assertThat(lockAcquired.await(10, TimeUnit.SECONDS)).isTrue();
                aboutToUpdate.countDown();
                CervezaResponse resp = cervezaService.actualizar(
                        creada.id(),
                        new CervezaRequest("Murken Double IPA", "Double IPA")
                );
                updateFinished.set(true);
                return resp;
            });

            assertThat(aboutToUpdate.await(10, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(250);
            assertThat(updateFinished.get()).isFalse();
            assertThat(updateFuture.isDone()).isFalse();

            releaseLock.countDown();
            stockFuture.get(10, TimeUnit.SECONDS);
            CervezaResponse updated = updateFuture.get(10, TimeUnit.SECONDS);

            assertThat(updated.nombre()).isEqualTo("Murken Double IPA");
            assertThat(updated.estilo()).isEqualTo("Double IPA");
            assertThat(updated.stockLitros()).isEqualByComparingTo("70.000");
        }

        CervezaResponse finalState = cervezaService.obtenerPorId(creada.id());
        assertThat(finalState.stockLitros()).isEqualByComparingTo("70.000");
        assertThat(finalState.nombre()).isEqualTo("Murken Double IPA");
    }

    @Test
    void cervezaDiezVentasGranelYDiezEdicionesParalelasConservanLitrosYKardexExactos() throws Exception {
        CervezaResponse cerveza = cervezaService.crear(new CervezaRequest("Murken Lager Paralela", "Lager"));
        cervezaService.aumentarStockLitros(cerveza.id(), new BigDecimal("200.000"));

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tasks.add(() -> {
                ventaService.registrar(new VentaRequest(
                        cerveza.id(),
                        TipoVenta.GRANEL,
                        new BigDecimal("10.000"),
                        null,
                        null,
                        new BigDecimal("3000.00"),
                        new BigDecimal("30000.00"),
                        "Venta paralela"
                ));
                return null;
            });
        }
        for (int i = 0; i < 10; i++) {
            final int idx = i;
            tasks.add(() -> {
                if (idx % 2 == 0) {
                    cervezaService.actualizar(
                            cerveza.id(),
                            new CervezaRequest("Murken Lager Paralela", "Pilsner")
                    );
                } else {
                    cervezaService.cambiarEstado(cerveza.id(), true);
                }
                return null;
            });
        }

        List<Throwable> errors = ejecutarSimultaneo(tasks);
        assertThat(errors).isEmpty();

        assertThat(cervezaService.obtenerPorId(cerveza.id()).stockLitros()).isEqualByComparingTo("100.000");
        BigDecimal sumaKardexSalida = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(cantidad), 0) FROM kardex_movimientos WHERE cerveza_id = ? AND tipo_movimiento = 'SALIDA' AND origen_tipo = 'VENTA'",
                BigDecimal.class,
                cerveza.id()
        );
        assertThat(sumaKardexSalida).isEqualByComparingTo("100.000");
    }

    @Test
    void produccionPrepararConcurrentePermiteSoloDosCoccionesSinDescuentosParciales() throws Exception {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Cocción PG", UnidadMedida.KG, new BigDecimal("15.000"))
        );
        InsumoResponse lupulo = insumoService.crear(
                new InsumoRequest("Lúpulo Cocción PG", UnidadMedida.G, new BigDecimal("5.000"))
        );
        insumoService.aumentarStock(malta.id(), new BigDecimal("20.000"));
        insumoService.aumentarStock(lupulo.id(), new BigDecimal("10.000"));

        CervezaResponse ipa = cervezaService.crear(new CervezaRequest("IPA Cocción PG", "IPA"));
        RecetaResponse receta = recetaService.crear(new RecetaRequest(
                "Receta IPA 50L",
                ipa.id(),
                new BigDecimal("50.000"),
                List.of(
                        new RecetaInsumoRequest(malta.id(), new BigDecimal("10.000")),
                        new RecetaInsumoRequest(lupulo.id(), new BigDecimal("5.000"))
                )
        ));

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            tasks.add(() -> {
                produccionService.preparar(new PrepararProduccionRequest(receta.id(), "Lote concurrente"));
                return null;
            });
        }

        List<Throwable> errors = ejecutarSimultaneo(tasks);
        assertThat(errors).hasSize(3);
        assertThat(errors).allSatisfy(ex -> assertThat(ex).isInstanceOf(InsumosInsuficientesException.class));

        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("0.000");
        assertThat(insumoService.obtenerPorId(lupulo.id()).stockActual()).isEqualByComparingTo("0.000");
        assertThat(cervezaService.obtenerPorId(ipa.id()).stockLitros()).isEqualByComparingTo("100.000");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM producciones", Integer.class)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'PRODUCCION'",
                Integer.class
        )).isEqualTo(6);
        assertThat(alertaService.contarActivas()).isEqualTo(2L);
    }

    @Test
    void barrilEmbarrilarYDobleAnulacionSimultaneaGarantizanUnicaEjecucion() throws Exception {
        // 1. Concurrencia en BarrilService.embarrilar: 100 L, 5 hilos x 1 barril de 30 L -> 3 éxitos, 2 fallos
        CervezaResponse stout = cervezaService.crear(new CervezaRequest("Stout Barril PG", "Stout"));
        cervezaService.aumentarStockLitros(stout.id(), new BigDecimal("100.000"));

        List<Callable<Void>> embarriladoTasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            embarriladoTasks.add(() -> {
                barrilService.embarrilar(new EmbarrilarRequest(stout.id(), CapacidadBarril.L30, 1, "Embarrilado PG"));
                return null;
            });
        }
        List<Throwable> embarriladoErrors = ejecutarSimultaneo(embarriladoTasks);
        assertThat(embarriladoErrors).hasSize(2);
        assertThat(embarriladoErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(StockLitrosInsuficienteException.class));
        assertThat(cervezaService.obtenerPorId(stout.id()).stockLitros()).isEqualByComparingTo("10.000");
        assertThat(barrilService.listarStock(stout.id(), CapacidadBarril.L30).getFirst().cantidadLlenos()).isEqualTo(3);

        // 2. Doble anulación simultánea sobre Compra
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Anulación PG", UnidadMedida.KG, new BigDecimal("5.000"))
        );
        CompraResponse compra = compraService.registrar(new CompraRequest(
                malta.id(), new BigDecimal("20.000"), new BigDecimal("1000.00"), new BigDecimal("20000.00"), null
        ));
        List<Callable<Void>> anularCompraTasks = crearTareas(5, () -> {
            compraService.anular(compra.id(), new AnularCompraRequest("Anulación concurrente"));
            return null;
        });
        List<Throwable> anularCompraErrors = ejecutarSimultaneo(anularCompraTasks);
        assertThat(anularCompraErrors).hasSize(4);
        assertThat(anularCompraErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(CompraYaAnuladaException.class));
        assertThat(insumoService.obtenerPorId(malta.id()).stockActual()).isEqualByComparingTo("0.000");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'ANULACION_COMPRA' AND origen_id = ?",
                Integer.class,
                compra.id()
        )).isEqualTo(1);

        // 3. Doble anulación simultánea sobre Embarrilado
        CervezaResponse amber = cervezaService.crear(new CervezaRequest("Amber Anulación PG", "Amber"));
        cervezaService.aumentarStockLitros(amber.id(), new BigDecimal("40.000"));
        EmbarriladoResponse embarrilado = barrilService.embarrilar(
                new EmbarrilarRequest(amber.id(), CapacidadBarril.L20, 2, null)
        );
        List<Callable<Void>> anularEmbarriladoTasks = crearTareas(5, () -> {
            barrilService.anularEmbarrilado(embarrilado.id(), new AnularEmbarriladoRequest("Error embarrilado"));
            return null;
        });
        List<Throwable> anularEmbarriladoErrors = ejecutarSimultaneo(anularEmbarriladoTasks);
        assertThat(anularEmbarriladoErrors).hasSize(4);
        assertThat(anularEmbarriladoErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(EmbarriladoYaAnuladoException.class));
        assertThat(cervezaService.obtenerPorId(amber.id()).stockLitros()).isEqualByComparingTo("40.000");
        assertThat(barrilService.listarStock(amber.id(), CapacidadBarril.L20).getFirst().cantidadLlenos()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'ANULACION_EMBARRILADO' AND origen_id = ?",
                Integer.class,
                embarrilado.id()
        )).isEqualTo(2);

        // 4. Doble anulación simultánea sobre Venta GRANEL
        VentaResponse ventaGranel = ventaService.registrar(new VentaRequest(
                amber.id(), TipoVenta.GRANEL, new BigDecimal("15.000"), null, null,
                new BigDecimal("3000.00"), new BigDecimal("45000.00"), null
        ));
        List<Callable<Void>> anularGranelTasks = crearTareas(5, () -> {
            ventaService.anular(ventaGranel.id(), new AnularVentaRequest("Anulación granel"));
            return null;
        });
        List<Throwable> anularGranelErrors = ejecutarSimultaneo(anularGranelTasks);
        assertThat(anularGranelErrors).hasSize(4);
        assertThat(anularGranelErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(VentaYaAnuladaException.class));
        assertThat(cervezaService.obtenerPorId(amber.id()).stockLitros()).isEqualByComparingTo("40.000");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'ANULACION_VENTA' AND origen_id = ?",
                Integer.class,
                ventaGranel.id()
        )).isEqualTo(1);

        // 5. Doble anulación simultánea sobre Venta BARRIL
        CervezaResponse pilsen = cervezaService.crear(new CervezaRequest("Pilsen Anulación PG", "Pilsner"));
        cervezaService.aumentarStockLitros(pilsen.id(), new BigDecimal("60.000"));
        barrilService.embarrilar(new EmbarrilarRequest(pilsen.id(), CapacidadBarril.L20, 3, null));
        VentaResponse ventaBarril = ventaService.registrar(new VentaRequest(
                pilsen.id(), TipoVenta.BARRIL, null, 20, 2,
                new BigDecimal("60000.00"), new BigDecimal("120000.00"), null
        ));
        List<Callable<Void>> anularBarrilTasks = crearTareas(5, () -> {
            ventaService.anular(ventaBarril.id(), new AnularVentaRequest("Anulación barril"));
            return null;
        });
        List<Throwable> anularBarrilErrors = ejecutarSimultaneo(anularBarrilTasks);
        assertThat(anularBarrilErrors).hasSize(4);
        assertThat(anularBarrilErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(VentaYaAnuladaException.class));
        assertThat(barrilService.listarStock(pilsen.id(), CapacidadBarril.L20).getFirst().cantidadLlenos()).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM kardex_movimientos WHERE origen_tipo = 'ANULACION_VENTA' AND origen_id = ?",
                Integer.class,
                ventaBarril.id()
        )).isEqualTo(1);
    }

    @Test
    void ventaRegistrarConcurrenteGranelYBarrilEvitaSobregiroDeStock() throws Exception {
        // GRANEL: 50 L, 5 hilos x 20 L -> 2 éxitos, 3 fallos, quedan 10 L
        CervezaResponse granelCerveza = cervezaService.crear(new CervezaRequest("Golden Venta PG", "Golden"));
        cervezaService.aumentarStockLitros(granelCerveza.id(), new BigDecimal("50.000"));

        List<Callable<Void>> granelTasks = crearTareas(5, () -> {
            ventaService.registrar(new VentaRequest(
                    granelCerveza.id(),
                    TipoVenta.GRANEL,
                    new BigDecimal("20.000"),
                    null,
                    null,
                    new BigDecimal("3000.00"),
                    new BigDecimal("60000.00"),
                    null
            ));
            return null;
        });
        List<Throwable> granelErrors = ejecutarSimultaneo(granelTasks);
        assertThat(granelErrors).hasSize(3);
        assertThat(granelErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(StockLitrosInsuficienteException.class));
        assertThat(cervezaService.obtenerPorId(granelCerveza.id()).stockLitros()).isEqualByComparingTo("10.000");

        // BARRIL: 2 barriles de 20 L, 5 hilos x 1 barril -> 2 éxitos, 3 fallos, quedan 0 barriles
        CervezaResponse barrilCerveza = cervezaService.crear(new CervezaRequest("Porter Venta PG", "Porter"));
        cervezaService.aumentarStockLitros(barrilCerveza.id(), new BigDecimal("40.000"));
        barrilService.embarrilar(new EmbarrilarRequest(barrilCerveza.id(), CapacidadBarril.L20, 2, null));

        List<Callable<Void>> barrilTasks = crearTareas(5, () -> {
            ventaService.registrar(new VentaRequest(
                    barrilCerveza.id(),
                    TipoVenta.BARRIL,
                    null,
                    20,
                    1,
                    new BigDecimal("60000.00"),
                    new BigDecimal("60000.00"),
                    null
            ));
            return null;
        });
        List<Throwable> barrilErrors = ejecutarSimultaneo(barrilTasks);
        assertThat(barrilErrors).hasSize(3);
        assertThat(barrilErrors).allSatisfy(ex -> assertThat(ex).isInstanceOf(BarrilesInsuficientesException.class));
        assertThat(barrilService.listarStock(barrilCerveza.id(), CapacidadBarril.L20).getFirst().cantidadLlenos()).isZero();
    }

    private static List<Callable<Void>> crearTareas(int count, Callable<Void> action) {
        List<Callable<Void>> tasks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            tasks.add(action);
        }
        return tasks;
    }

    private static List<Throwable> ejecutarSimultaneo(List<Callable<Void>> tasks)
            throws InterruptedException, TimeoutException {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> failures = new ArrayList<>();

        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            List<Future<?>> futures = new ArrayList<>(tasks.size());
            for (Callable<Void> task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                    return task.call();
                }));
            }

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<?> future : futures) {
                try {
                    future.get(15, TimeUnit.SECONDS);
                } catch (ExecutionException ex) {
                    failures.add(ex.getCause());
                }
            }
        }
        return failures;
    }
}
