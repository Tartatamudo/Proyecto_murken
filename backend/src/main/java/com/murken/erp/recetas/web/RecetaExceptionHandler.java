package com.murken.erp.recetas.web;

import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.recetas.domain.RecetaDuplicadaException;
import com.murken.erp.recetas.domain.RecetaNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = RecetaController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RecetaExceptionHandler {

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

    @ExceptionHandler(RecetaDuplicadaException.class)
    public ProblemDetail handleRecetaDuplicada(RecetaDuplicadaException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Receta duplicada");
        return problem;
    }
}
