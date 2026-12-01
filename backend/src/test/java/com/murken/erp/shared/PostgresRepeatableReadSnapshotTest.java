package com.murken.erp.shared;

import com.murken.erp.alertas.service.AlertaService;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.dto.EmbarrilarRequest;
import com.murken.erp.barriles.service.BarrilService;
import com.murken.erp.cervezas.dto.CervezaRequest;
import com.murken.erp.cervezas.dto.CervezaResponse;
import com.murken.erp.cervezas.service.CervezaService;
import com.murken.erp.compras.dto.CompraRequest;
import com.murken.erp.compras.service.CompraService;
import com.murken.erp.dashboard.dto.DashboardResponse;
import com.murken.erp.dashboard.service.DashboardService;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.dto.InsumoRequest;
import com.murken.erp.insumos.dto.InsumoResponse;
import com.murken.erp.insumos.service.InsumoService;
import com.murken.erp.kardex.domain.OrigenMovimientoKardex;
import com.murken.erp.stock.dto.StockGlobalResponse;
import com.murken.erp.stock.service.StockService;
import java.math.BigDecimal;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@Tag("postgres-integration")
@SpringBootTest
class PostgresRepeatableReadSnapshotTest extends PostgresIntegrationSupport {

    private final AtomicReference<Runnable> afterCervezasHook = new AtomicReference<>();
    private final AtomicReference<Runnable> afterAlertasHook = new AtomicReference<>();

    @Autowired
    private StockService stockService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private BarrilService barrilService;

    @Autowired
    private InsumoService insumoService;

    @Autowired
    private CompraService compraService;

    @MockitoSpyBean
    private CervezaService cervezaService;

    @MockitoSpyBean
    private AlertaService alertaService;

    @AfterEach
    void clearHooks() {
        afterCervezasHook.set(null);
        afterAlertasHook.set(null);
    }

    @Test
    void stockServiceMantieneInstantaneaUnicaAnteEmbarriladoConfirmadoEnParalelo() {
        CervezaResponse cerveza = cervezaService.crear(new CervezaRequest("Murken Snapshot IPA", "IPA"));
        cervezaService.aumentarStockLitros(cerveza.id(), new BigDecimal("100.000"));

        doAnswer(invocation -> {
            Object resultado = invocation.callRealMethod();
            Runnable hook = afterCervezasHook.getAndSet(null);
            if (hook != null) {
                hook.run();
            }
            return resultado;
        }).when(cervezaService).listar(any(), any());

        afterCervezasHook.set(() -> ejecutarEnHiloSeparado(() -> {
            barrilService.embarrilar(new EmbarrilarRequest(
                    cerveza.id(),
                    CapacidadBarril.L20,
                    2,
                    "Embarrilado durante lectura"
            ));
            return null;
        }));

        try {
            StockGlobalResponse instantanea = stockService.obtenerStockGlobal();

            assertThat(instantanea.cervezas()).hasSize(1);
            assertThat(instantanea.cervezas().getFirst().stockLitros()).isEqualByComparingTo("100.000");
            assertThat(instantanea.barriles()).isEmpty();

            StockGlobalResponse posterior = stockService.obtenerStockGlobal();

            assertThat(posterior.cervezas()).hasSize(1);
            assertThat(posterior.cervezas().getFirst().stockLitros()).isEqualByComparingTo("60.000");
            assertThat(posterior.barriles()).hasSize(1);
            assertThat(posterior.barriles().getFirst().capacidadLitros()).isEqualTo(20);
            assertThat(posterior.barriles().getFirst().cantidadLlenos()).isEqualTo(2);
        } finally {
            afterCervezasHook.set(null);
        }
    }

    @Test
    void dashboardServiceMantieneInstantaneaUnicaAnteCompraConfirmadaEnParalelo() {
        InsumoResponse malta = insumoService.crear(
                new InsumoRequest("Malta Snapshot PG", UnidadMedida.KG, new BigDecimal("10.000"))
        );

        doAnswer(invocation -> {
            Object resultado = invocation.callRealMethod();
            Runnable hook = afterAlertasHook.getAndSet(null);
            if (hook != null) {
                hook.run();
            }
            return resultado;
        }).when(alertaService).listarActivas();

        afterAlertasHook.set(() -> ejecutarEnHiloSeparado(() -> {
            compraService.registrar(new CompraRequest(
                    malta.id(),
                    new BigDecimal("25.000"),
                    new BigDecimal("1000.00"),
                    new BigDecimal("25000.00"),
                    "Compra durante lectura dashboard"
            ));
            return null;
        }));

        try {
            DashboardResponse instantanea = dashboardService.obtenerResumen();

            assertThat(instantanea.totalAlertasActivas()).isEqualTo(1L);
            assertThat(instantanea.alertasActivas()).hasSize(1);
            assertThat(instantanea.saldos().insumos()).hasSize(1);
            assertThat(instantanea.saldos().insumos().getFirst().stockActual()).isEqualByComparingTo("0.000");
            assertThat(instantanea.operacionesRecientes()).isEmpty();

            DashboardResponse posterior = dashboardService.obtenerResumen();

            assertThat(posterior.totalAlertasActivas()).isZero();
            assertThat(posterior.alertasActivas()).isEmpty();
            assertThat(posterior.saldos().insumos()).hasSize(1);
            assertThat(posterior.saldos().insumos().getFirst().stockActual()).isEqualByComparingTo("25.000");
            assertThat(posterior.operacionesRecientes()).hasSize(1);
            assertThat(posterior.operacionesRecientes().getFirst().origenTipo())
                    .isEqualTo(OrigenMovimientoKardex.COMPRA);
        } finally {
            afterAlertasHook.set(null);
        }
    }

    private static <T> T ejecutarEnHiloSeparado(Callable<T> action) {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<T> future = executor.submit(action);
            return future.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(ex);
        } catch (ExecutionException ex) {
            throw new RuntimeException(ex.getCause());
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
