package com.murken.erp.kardex.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "kardex_movimientos")
public class KardexMovimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_tipo", nullable = false, updatable = false, length = 20)
    private ItemTipoKardex itemTipo;

    @Column(name = "insumo_id", updatable = false)
    private Long insumoId;

    @Column(name = "cerveza_id", updatable = false)
    private Long cervezaId;

    @Column(name = "barril_stock_id", updatable = false)
    private Long barrilStockId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_movimiento", nullable = false, updatable = false, length = 20)
    private TipoMovimientoKardex tipoMovimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen_tipo", nullable = false, updatable = false, length = 30)
    private OrigenMovimientoKardex origenTipo;

    @Column(name = "origen_id", nullable = false, updatable = false)
    private Long origenId;

    @Column(name = "cantidad", nullable = false, updatable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "saldo_resultante", nullable = false, updatable = false, precision = 12, scale = 3)
    private BigDecimal saldoResultante;

    @Column(name = "descripcion", updatable = false, length = 255)
    private String descripcion;

    protected KardexMovimiento() {
    }

    private KardexMovimiento(
            OffsetDateTime fecha,
            ItemTipoKardex itemTipo,
            Long insumoId,
            Long cervezaId,
            Long barrilStockId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        validarReferenciaXor(itemTipo, insumoId, cervezaId, barrilStockId);
        if (tipoMovimiento == null) {
            throw new IllegalArgumentException("El tipo de movimiento es obligatorio");
        }
        if (origenTipo == null) {
            throw new IllegalArgumentException("El tipo de origen es obligatorio");
        }
        if (origenId == null || origenId <= 0) {
            throw new IllegalArgumentException("El identificador de origen debe ser mayor a 0");
        }

        this.fecha = (fecha != null) ? fecha : OffsetDateTime.now(ZoneOffset.UTC);
        this.itemTipo = itemTipo;
        this.insumoId = insumoId;
        this.cervezaId = cervezaId;
        this.barrilStockId = barrilStockId;
        this.tipoMovimiento = tipoMovimiento;
        this.origenTipo = origenTipo;
        this.origenId = origenId;
        this.cantidad = normalizarCantidadPositiva(cantidad);
        this.saldoResultante = normalizarSaldoNoNegativo(saldoResultante);
        this.descripcion = normalizarDescripcion(descripcion);
    }

    public static KardexMovimiento crear(
            ItemTipoKardex itemTipo,
            Long insumoId,
            Long cervezaId,
            Long barrilStockId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion,
            OffsetDateTime fecha
    ) {
        return new KardexMovimiento(
                fecha,
                itemTipo,
                insumoId,
                cervezaId,
                barrilStockId,
                tipoMovimiento,
                origenTipo,
                origenId,
                cantidad,
                saldoResultante,
                descripcion
        );
    }

    public static KardexMovimiento paraInsumo(
            Long insumoId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return crear(
                ItemTipoKardex.INSUMO,
                insumoId,
                null,
                null,
                tipoMovimiento,
                origenTipo,
                origenId,
                cantidad,
                saldoResultante,
                descripcion,
                null
        );
    }

    public static KardexMovimiento paraCerveza(
            Long cervezaId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return crear(
                ItemTipoKardex.CERVEZA,
                null,
                cervezaId,
                null,
                tipoMovimiento,
                origenTipo,
                origenId,
                cantidad,
                saldoResultante,
                descripcion,
                null
        );
    }

    public static KardexMovimiento paraBarril(
            Long barrilStockId,
            TipoMovimientoKardex tipoMovimiento,
            OrigenMovimientoKardex origenTipo,
            Long origenId,
            BigDecimal cantidad,
            BigDecimal saldoResultante,
            String descripcion
    ) {
        return crear(
                ItemTipoKardex.BARRIL,
                null,
                null,
                barrilStockId,
                tipoMovimiento,
                origenTipo,
                origenId,
                cantidad,
                saldoResultante,
                descripcion,
                null
        );
    }

    @PrePersist
    void prePersist() {
        if (this.fecha == null) {
            this.fecha = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    private static void validarReferenciaXor(
            ItemTipoKardex itemTipo,
            Long insumoId,
            Long cervezaId,
            Long barrilStockId
    ) {
        if (itemTipo == null) {
            throw new IllegalArgumentException("El tipo de ítem es obligatorio");
        }
        int presentes = (insumoId != null ? 1 : 0)
                + (cervezaId != null ? 1 : 0)
                + (barrilStockId != null ? 1 : 0);
        if (presentes != 1) {
            throw new IllegalArgumentException(
                    "Debe especificar exactamente una referencia de ítem (insumoId, cervezaId o barrilStockId)"
            );
        }
        switch (itemTipo) {
            case INSUMO -> {
                if (insumoId == null || insumoId <= 0) {
                    throw new IllegalArgumentException("El identificador de insumo debe ser mayor a 0");
                }
            }
            case CERVEZA -> {
                if (cervezaId == null || cervezaId <= 0) {
                    throw new IllegalArgumentException("El identificador de cerveza debe ser mayor a 0");
                }
            }
            case BARRIL -> {
                if (barrilStockId == null || barrilStockId <= 0) {
                    throw new IllegalArgumentException("El identificador de barril debe ser mayor a 0");
                }
            }
        }
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del movimiento debe ser mayor a 0");
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del movimiento debe ser mayor a 0");
        }
        return normalizada;
    }

    private static BigDecimal normalizarSaldoNoNegativo(BigDecimal saldoResultante) {
        if (saldoResultante == null || saldoResultante.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo resultante no puede ser negativo");
        }
        BigDecimal normalizado = saldoResultante.setScale(3, RoundingMode.HALF_UP);
        if (normalizado.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo resultante no puede ser negativo");
        }
        return normalizado;
    }

    private static String normalizarDescripcion(String descripcion) {
        if (descripcion == null) {
            return null;
        }
        String limpia = descripcion.trim();
        if (limpia.isEmpty()) {
            return null;
        }
        if (limpia.length() > 255) {
            throw new IllegalArgumentException("La descripción no puede superar los 255 caracteres");
        }
        return limpia;
    }

    public Long getId() {
        return id;
    }

    public OffsetDateTime getFecha() {
        return fecha;
    }

    public ItemTipoKardex getItemTipo() {
        return itemTipo;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public Long getBarrilStockId() {
        return barrilStockId;
    }

    public TipoMovimientoKardex getTipoMovimiento() {
        return tipoMovimiento;
    }

    public OrigenMovimientoKardex getOrigenTipo() {
        return origenTipo;
    }

    public Long getOrigenId() {
        return origenId;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getSaldoResultante() {
        return saldoResultante;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
