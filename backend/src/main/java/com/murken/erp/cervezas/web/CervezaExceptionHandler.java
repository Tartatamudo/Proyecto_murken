package com.murken.erp.cervezas.web;

import com.murken.erp.cervezas.domain.CervezaDuplicadaException;
import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = CervezaController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CervezaExceptionHandler {

    @ExceptionHandler(CervezaNotFoundException.class)
    public ProblemDetail handleNotFound(CervezaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Cerveza no encontrada");
        return problem;
    }

    @ExceptionHandler(CervezaDuplicadaException.class)
    public ProblemDetail handleDuplicada(CervezaDuplicadaException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Cerveza duplicada");
        return problem;
    }

    @ExceptionHandler(StockLitrosInsuficienteException.class)
    public ProblemDetail handleStockLitrosInsuficiente(StockLitrosInsuficienteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock a granel insuficiente");
        problem.setProperty("cervezaId", ex.getCervezaId());
        problem.setProperty("stockLitros", ex.getStockLitros());
        problem.setProperty("litrosSolicitados", ex.getLitrosSolicitados());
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
}
