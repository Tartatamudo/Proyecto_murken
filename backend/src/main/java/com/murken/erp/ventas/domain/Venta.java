package com.murken.erp.ventas.domain;

import com.murken.erp.barriles.domain.CapacidadBarril;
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
import java.util.Objects;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cerveza_id", nullable = false, updatable = false)
    private Long cervezaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_venta", nullable = false, length = 20, updatable = false)
    private TipoVenta tipoVenta;

    @Column(name = "barril_stock_id", updatable = false)
    private Long barrilStockId;

    @Column(name = "capacidad_barril_litros", updatable = false)
    private Integer capacidadBarrilLitros;

    @Column(name = "cantidad_barriles", updatable = false)
    private Integer cantidadBarriles;

    @Column(name = "litros", nullable = false, precision = 12, scale = 3, updatable = false)
    private BigDecimal litros;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal precioUnitario;

    @Column(name = "precio_total", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal precioTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoVenta estado = EstadoVenta.ACTIVA;

    @Column(name = "fecha", nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "observacion", length = 255, updatable = false)
    private String observacion;

    @Column(name = "anulada_en")
    private OffsetDateTime anuladaEn;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @Column(name = "anulado_por", length = 100)
    private String anuladoPor;

    protected Venta() {
    }

    private Venta(
            Long cervezaId,
            TipoVenta tipoVenta,
            Long barrilStockId,
            Integer capacidadBarrilLitros,
            Integer cantidadBarriles,
            BigDecimal litros,
            BigDecimal precioUnitario,
            BigDecimal precioTotal,
            String observacion
    ) {
        this.cervezaId = Objects.requireNonNull(cervezaId, "La cerveza es obligatoria");
        this.tipoVenta = Objects.requireNonNull(tipoVenta, "El tipo de venta es obligatorio");
        this.barrilStockId = barrilStockId;
        this.capacidadBarrilLitros = capacidadBarrilLitros;
        this.cantidadBarriles = cantidadBarriles;
        this.litros = normalizarLitrosPositivos(litros);
        this.precioUnitario = normalizarMontoNoNegativo(precioUnitario, "El precio unitario");
        this.precioTotal = normalizarMontoNoNegativo(precioTotal, "El precio total");
        this.estado = EstadoVenta.ACTIVA;
        this.observacion = normalizarTextoOpcional(observacion, "La observación");
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.fecha = ahora;
        this.createdAt = ahora;
    }

    public static Venta granel(
            Long cervezaId,
            BigDecimal litros,
            BigDecimal precioUnitario,
            BigDecimal precioTotal,
            String observacion
    ) {
        return new Venta(
                cervezaId,
                TipoVenta.GRANEL,
                null,
                null,
                null,
                litros,
                precioUnitario,
                precioTotal,
                observacion
        );
    }

    public static Venta barril(
            Long cervezaId,
            Long barrilStockId,
            CapacidadBarril capacidad,
            int cantidadBarriles,
            BigDecimal litros,
            BigDecimal precioUnitario,
            BigDecimal precioTotal,
            String observacion
    ) {
        Objects.requireNonNull(barrilStockId, "El stock de barril es obligatorio");
        Objects.requireNonNull(capacidad, "La capacidad de barril es obligatoria");
        if (cantidadBarriles <= 0) {
            throw new IllegalArgumentException("La cantidad de barriles debe ser mayor a 0");
        }
        return new Venta(
                cervezaId,
                TipoVenta.BARRIL,
                barrilStockId,
                capacidad.getLitros(),
                cantidadBarriles,
                litros,
                precioUnitario,
                precioTotal,
                observacion
        );
    }

    public void anular(String motivo, OffsetDateTime anuladaEn) {
        if (this.estado == EstadoVenta.ANULADA) {
            throw new VentaYaAnuladaException(this.id);
        }
        String motivoNormalizado = normalizarTextoObligatorio(motivo, "El motivo de anulación");
        this.estado = EstadoVenta.ANULADA;
        this.anuladaEn = Objects.requireNonNull(anuladaEn, "La fecha de anulación es obligatoria");
        this.motivoAnulacion = motivoNormalizado;
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        if (this.createdAt == null) {
            this.createdAt = ahora;
        }
        if (this.fecha == null) {
            this.fecha = this.createdAt;
        }
        if (this.estado == null) {
            this.estado = EstadoVenta.ACTIVA;
        }
    }

    private static BigDecimal normalizarLitrosPositivos(BigDecimal litros) {
        if (litros == null || litros.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros de venta deben ser mayores a 0");
        }
        BigDecimal normalizados = litros.setScale(3, RoundingMode.HALF_UP);
        if (normalizados.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros de venta deben ser mayores a 0");
        }
        return normalizados;
    }

    private static BigDecimal normalizarMontoNoNegativo(BigDecimal monto, String campo) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(campo + " no puede ser negativo");
        }
        return monto.setScale(2, RoundingMode.HALF_UP);
    }

    private static String normalizarTextoOpcional(String valor, String campo) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(campo + " no puede superar los 255 caracteres");
        }
        return limpio;
    }

    private static String normalizarTextoObligatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > 255) {
            throw new IllegalArgumentException(campo + " no puede superar los 255 caracteres");
        }
        return limpio;
    }

    public Long getId() {
        return id;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public TipoVenta getTipoVenta() {
        return tipoVenta;
    }

    public Long getBarrilStockId() {
        return barrilStockId;
    }

    public Integer getCapacidadBarrilLitros() {
        return capacidadBarrilLitros;
    }

    public Integer getCantidadBarriles() {
        return cantidadBarriles;
    }

    public BigDecimal getLitros() {
        return litros;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getPrecioTotal() {
        return precioTotal;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public OffsetDateTime getFecha() {
        return fecha;
    }

    public String getObservacion() {
        return observacion;
    }

    public OffsetDateTime getAnuladaEn() {
        return anuladaEn;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = normalizarTextoOpcional(createdBy, "El actor de creación");
    }

    public void setAnuladoPor(String anuladoPor) {
        this.anuladoPor = normalizarTextoOpcional(anuladoPor, "El actor de anulación");
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getAnuladoPor() {
        return anuladoPor;
    }
}
