package com.murken.erp.produccion.web;

import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.produccion.domain.CervezaInactivaProduccionException;
import com.murken.erp.produccion.domain.InsumosInsuficientesException;
import com.murken.erp.produccion.domain.ProduccionNotFoundException;
import com.murken.erp.produccion.domain.RecetaInactivaProduccionException;
import com.murken.erp.recetas.domain.RecetaNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = ProduccionController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProduccionExceptionHandler {

    @ExceptionHandler(InsumosInsuficientesException.class)
    public ProblemDetail handleInsumosInsuficientes(InsumosInsuficientesException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock insuficiente de insumos");
        problem.setProperty("recetaId", ex.getRecetaId());
        problem.setProperty("recetaNombre", ex.getRecetaNombre());
        problem.setProperty("faltantes", ex.getFaltantes());
        return problem;
    }

    @ExceptionHandler(RecetaInactivaProduccionException.class)
    public ProblemDetail handleRecetaInactiva(RecetaInactivaProduccionException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Receta inactiva");
        problem.setProperty("recetaId", ex.getRecetaId());
        return problem;
    }

    @ExceptionHandler(CervezaInactivaProduccionException.class)
    public ProblemDetail handleCervezaInactiva(CervezaInactivaProduccionException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Cerveza inactiva");
        problem.setProperty("cervezaId", ex.getCervezaId());
        return problem;
    }

    @ExceptionHandler(ProduccionNotFoundException.class)
    public ProblemDetail handleProduccionNotFound(ProduccionNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Producción no encontrada");
        return problem;
    }

    @ExceptionHandler(RecetaNotFoundException.class)
    public ProblemDetail handleRecetaNotFound(RecetaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Receta no encontrada");
        return problem;
    }

    @ExceptionHandler(CervezaNotFoundException.class)
    public ProblemDetail handleCervezaNotFound(CervezaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Cerveza no encontrada");
        return problem;
    }

    @ExceptionHandler(InsumoNotFoundException.class)
    public ProblemDetail handleInsumoNotFound(InsumoNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Insumo no encontrado");
        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String detalle = "El parámetro '" + ex.getName() + "' tiene un valor inválido";
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problem.setTitle("Parámetro inválido");
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud JSON es inválido o tiene un formato incorrecto"
        );
        problem.setTitle("Datos inválidos");
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Solicitud inválida");
        return problem;
    }
}
