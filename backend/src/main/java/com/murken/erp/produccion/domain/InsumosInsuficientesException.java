package com.murken.erp.produccion.domain;

import com.murken.erp.produccion.dto.FaltanteInsumoDto;
import java.util.List;
import java.util.Objects;

public class InsumosInsuficientesException extends RuntimeException {

    private final Long recetaId;
    private final String recetaNombre;
    private final List<FaltanteInsumoDto> faltantes;

    public InsumosInsuficientesException(
            Long recetaId,
            String recetaNombre,
            List<FaltanteInsumoDto> faltantes
    ) {
        super("Stock insuficiente de insumos para preparar la receta '" + recetaNombre + "' (id: " + recetaId + ")");
        this.recetaId = Objects.requireNonNull(recetaId, "La receta es obligatoria");
        this.recetaNombre = recetaNombre;
        this.faltantes = faltantes == null ? List.of() : List.copyOf(faltantes);
    }

    public Long getRecetaId() {
        return recetaId;
    }

    public String getRecetaNombre() {
        return recetaNombre;
    }

    public List<FaltanteInsumoDto> getFaltantes() {
        return faltantes;
    }
}
