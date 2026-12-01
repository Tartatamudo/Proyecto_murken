package com.murken.erp.cervezas.domain;

import jakarta.persistence.Column;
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

@Entity
@Table(name = "cervezas")
public class Cerveza {

    private static final BigDecimal CERO_ESCALADO = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, unique = true, length = 120)
    private String nombre;

    @Column(name = "estilo", length = 80)
    private String estilo;

    @Column(name = "stock_litros", nullable = false, precision = 12, scale = 3)
    private BigDecimal stockLitros = CERO_ESCALADO;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Cerveza() {
    }

    public Cerveza(String nombre, String estilo) {
        this.nombre = normalizarNombre(nombre);
        this.estilo = normalizarEstilo(estilo);
        this.stockLitros = CERO_ESCALADO;
        this.activo = true;
    }

    public void actualizarMetadatos(String nombre, String estilo) {
        this.nombre = normalizarNombre(nombre);
        this.estilo = normalizarEstilo(estilo);
    }

    public void cambiarEstado(boolean activo) {
        this.activo = activo;
    }

    public void aumentarStockLitros(BigDecimal litros) {
        BigDecimal litrosNormalizados = validarLitrosPositivos(litros, "Los litros a aumentar deben ser mayor a 0");
        this.stockLitros = this.stockLitros.add(litrosNormalizados).setScale(3, RoundingMode.HALF_UP);
    }

    public void descontarStockLitros(BigDecimal litros) {
        BigDecimal litrosNormalizados = validarLitrosPositivos(litros, "Los litros a descontar deben ser mayor a 0");
        if (this.stockLitros.compareTo(litrosNormalizados) < 0) {
            throw new StockLitrosInsuficienteException(this.id, this.stockLitros, litrosNormalizados);
        }
        this.stockLitros = this.stockLitros.subtract(litrosNormalizados).setScale(3, RoundingMode.HALF_UP);
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = ahora;
        this.updatedAt = ahora;
        if (this.stockLitros == null) {
            this.stockLitros = CERO_ESCALADO;
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static String normalizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la cerveza es obligatorio");
        }
        String limpio = nombre.trim();
        if (limpio.length() > 120) {
            throw new IllegalArgumentException("El nombre de la cerveza no puede superar los 120 caracteres");
        }
        return limpio;
    }

    private static String normalizarEstilo(String estilo) {
        if (estilo == null || estilo.trim().isEmpty()) {
            return null;
        }
        String limpio = estilo.trim();
        if (limpio.length() > 80) {
            throw new IllegalArgumentException("El estilo de la cerveza no puede superar los 80 caracteres");
        }
        return limpio;
    }

    private static BigDecimal validarLitrosPositivos(BigDecimal litros, String mensajeError) {
        if (litros == null || litros.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        BigDecimal normalizados = litros.setScale(3, RoundingMode.HALF_UP);
        if (normalizados.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(mensajeError);
        }
        return normalizados;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEstilo() {
        return estilo;
    }

    public BigDecimal getStockLitros() {
        return stockLitros;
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
