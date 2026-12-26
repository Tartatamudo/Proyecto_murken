package com.murken.erp.recetas.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Entity
@Table(name = "recetas")
public class Receta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, unique = true, length = 120)
    private String nombre;

    @Column(name = "cerveza_id", nullable = false)
    private Long cervezaId;

    @Column(name = "litros_rendimiento", nullable = false, precision = 12, scale = 3)
    private BigDecimal litrosRendimiento;

    @Column(name = "activa", nullable = false)
    private boolean activa = true;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "receta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RecetaInsumo> insumos = new ArrayList<>();

    protected Receta() {
    }

    public Receta(String nombre, Long cervezaId, BigDecimal litrosRendimiento) {
        this.nombre = normalizarNombre(nombre);
        this.cervezaId = validarCervezaId(cervezaId);
        this.litrosRendimiento = normalizarLitrosPositivos(litrosRendimiento);
        this.activa = true;
    }

    public Receta(
            String nombre,
            Long cervezaId,
            BigDecimal litrosRendimiento,
            Map<Long, BigDecimal> insumosPorId
    ) {
        this(nombre, cervezaId, litrosRendimiento);
        reemplazarInsumos(insumosPorId);
    }

    public void actualizarMetadatos(String nombre, Long cervezaId, BigDecimal litrosRendimiento) {
        this.nombre = normalizarNombre(nombre);
        this.cervezaId = validarCervezaId(cervezaId);
        this.litrosRendimiento = normalizarLitrosPositivos(litrosRendimiento);
    }

    public void cambiarEstado(boolean activa) {
        this.activa = activa;
    }

    /**
     * Reconcilia los ingredientes por {@code insumoId} evitando {@code clear() + addAll()} en el mismo flush,
     * para que Hibernate no ejecute INSERT antes de DELETE sobre {@code uq_receta_insumos}.
     */
    public void reemplazarInsumos(Map<Long, BigDecimal> nuevosPorInsumoId) {
        if (nuevosPorInsumoId == null || nuevosPorInsumoId.isEmpty()) {
            throw new IllegalArgumentException("La receta debe incluir al menos un insumo");
        }

        Map<Long, BigDecimal> normalizados = new TreeMap<>();
        for (Map.Entry<Long, BigDecimal> entry : nuevosPorInsumoId.entrySet()) {
            Long insumoId = entry.getKey();
            if (insumoId == null) {
                throw new IllegalArgumentException("El identificador del insumo es obligatorio");
            }
            BigDecimal cantidad = normalizarCantidadPositiva(entry.getValue());
            normalizados.put(insumoId, cantidad);
        }

        this.insumos.removeIf(item -> !normalizados.containsKey(item.getInsumoId()));

        Map<Long, RecetaInsumo> existentesPorInsumoId = new LinkedHashMap<>();
        for (RecetaInsumo existente : this.insumos) {
            if (existentesPorInsumoId.put(existente.getInsumoId(), existente) != null) {
                throw new IllegalStateException("Insumo duplicado en la receta: " + existente.getInsumoId());
            }
        }

        for (Map.Entry<Long, BigDecimal> entry : normalizados.entrySet()) {
            Long insumoId = entry.getKey();
            BigDecimal cantidad = entry.getValue();
            RecetaInsumo existente = existentesPorInsumoId.get(insumoId);
            if (existente != null) {
                existente.actualizarCantidad(cantidad);
            } else {
                this.insumos.add(new RecetaInsumo(this, insumoId, cantidad));
            }
        }
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime ahora = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = ahora;
        this.updatedAt = ahora;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static String normalizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la receta es obligatorio");
        }
        String limpio = nombre.trim();
        if (limpio.length() > 120) {
            throw new IllegalArgumentException("El nombre de la receta no puede superar los 120 caracteres");
        }
        return limpio;
    }

    private static Long validarCervezaId(Long cervezaId) {
        if (cervezaId == null) {
            throw new IllegalArgumentException("La cerveza es obligatoria");
        }
        return cervezaId;
    }

    private static BigDecimal normalizarLitrosPositivos(BigDecimal litros) {
        if (litros == null || litros.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros de rendimiento deben ser mayor a 0");
        }
        BigDecimal normalizados = litros.setScale(3, RoundingMode.HALF_UP);
        if (normalizados.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los litros de rendimiento deben ser mayor a 0");
        }
        return normalizados;
    }

    private static BigDecimal normalizarCantidadPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del insumo debe ser mayor a 0");
        }
        BigDecimal normalizada = cantidad.setScale(3, RoundingMode.HALF_UP);
        if (normalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad del insumo debe ser mayor a 0");
        }
        return normalizada;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Long getCervezaId() {
        return cervezaId;
    }

    public BigDecimal getLitrosRendimiento() {
        return litrosRendimiento;
    }

    public boolean isActiva() {
        return activa;
    }

    public Long getVersion() {
        return version;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<RecetaInsumo> getInsumos() {
        return Collections.unmodifiableList(insumos);
    }
}
