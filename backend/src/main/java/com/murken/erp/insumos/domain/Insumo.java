package com.murken.erp.insumos.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Entity
@Table(name = "insumos")
public class Insumo {

    private static final BigDecimal CERO_ESCALADO = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, unique = true, length = 120)
    private String nombre;

    @Convert(converter = UnidadMedidaConverter.class)
    @Column(name = "unidad_medida", nullable = false, length = 20)
    private UnidadMedida unidadMedida;

    @Column(name = "stock_actual", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockActual = CERO_ESCALADO;

    @Column(name = "stock_minimo", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockMinimo = CERO_ESCALADO;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Insumo() {
    }

    public Insumo(String nombre, UnidadMedida unidadMedida, BigDecimal stockMinimo) {
        this.nombre = normalizarNombre(nombre);
        this.unidadMedida = Objects.requireNonNull(unidadMedida, "La unidad de medida es obligatoria");
        this.stockActual = CERO_ESCALADO;
        this.stockMinimo = normalizarStockMinimo(stockMinimo);
        this.activo = true;
    }

    public void actualizarMetadatos(String nombre, UnidadMedida unidadMedida, BigDecimal stockMinimo) {
        this.nombre = normalizarNombre(nombre);
        this.unidadMedida = Objects.requireNonNull(unidadMedida, "La unidad de medida es obligatoria");
        this.stockMinimo = normalizarStockMinimo(stockMinimo);
    }

    public void cambiarEstado(boolean activo) {
        this.activo = activo;
    }

    public void aumentarStock(BigDecimal cantidad) {
        BigDecimal cantidadNormalizada = validarCantidadPositiva(cantidad, "La cantidad a aumentar debe ser mayor a 0");
        this.stockActual = this.stockActual.add(cantidadNormalizada).setScale(3, RoundingMode.HALF_UP);
    }

    public void descontarStock(BigDecimal cantidad) {
        BigDecimal cantidadNormalizada = validarCantidadPositiva(cantidad, "La cantidad a descontar debe ser mayor a 0");
        if (this.stockActual.compareTo(cantidadNormalizada) < 0) {
            throw new StockInsuficienteException(this.id, this.stockActual, cantidadNormalizada);
        }
        this.stockActual = this.stockActual.subtract(cantidadNormalizada).setScale(3, RoundingMode.HALF_UP);
    }

    public boolean isEnAlerta() {
        return this.stockActual.compareTo(this.stockMinimo) <= 0;
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = ahora;
        this.updatedAt = ahora;
        if (this.stockActual == null) {
            this.stockActual = CERO_ESCALADO;
        }
        if (this.stockMinimo == null) {
            this.stockMinimo = CERO_ESCALADO;
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static String normalizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del insumo es obligatorio");
        }
        String limpio = nombre.trim();
        if (limpio.length() > 120) {
            throw new IllegalArgumentException("El nombre del insumo no puede superar los 120 caracteres");
        }
        return limpio;
    }

    private static BigDecimal normalizarStockMinimo(BigDecimal stockMinimo) {
        if (stockMinimo == null || stockMinimo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El stock mínimo no puede ser negativo");
        }
        return stockMinimo.setScale(3, RoundingMode.HALF_UP);
    }

    private static BigDecimal validarCantidadPositiva(BigDecimal cantidad, String mensajeError) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        return normalizada;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public UnidadMedida getUnidadMedida() {
        return unidadMedida;
    }

    public BigDecimal getStockActual() {
        return stockActual;
    }

    public BigDecimal getStockMinimo() {
        return stockMinimo;
    }

    public boolean isActivo() {
        return activo;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
