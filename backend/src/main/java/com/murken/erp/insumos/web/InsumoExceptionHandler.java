package com.murken.erp.insumos.web;

import com.murken.erp.insumos.domain.InsumoDuplicadoException;
import com.murken.erp.insumos.domain.InsumoNotFoundException;
import com.murken.erp.insumos.domain.StockInsuficienteException;
import com.murken.erp.insumos.domain.UnidadMedida;
import com.murken.erp.insumos.domain.UnidadMedidaInmutableException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.ValueInstantiationException;

@RestControllerAdvice(assignableTypes = InsumoController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InsumoExceptionHandler {

    @ExceptionHandler(InsumoNotFoundException.class)
    public ProblemDetail handleNotFound(InsumoNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Insumo no encontrado");
        return problem;
    }

    @ExceptionHandler(InsumoDuplicadoException.class)
    public ProblemDetail handleDuplicado(InsumoDuplicadoException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Insumo duplicado");
        return problem;
    }

    @ExceptionHandler(StockInsuficienteException.class)
    public ProblemDetail handleStockInsuficiente(StockInsuficienteException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock insuficiente");
        problem.setProperty("insumoId", ex.getInsumoId());
        problem.setProperty("stockActual", ex.getStockActual());
        problem.setProperty("cantidadSolicitada", ex.getCantidadSolicitada());
        return problem;
    }

    @ExceptionHandler(UnidadMedidaInmutableException.class)
    public ProblemDetail handleUnidadMedidaInmutable(UnidadMedidaInmutableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Unidad de medida inmutable");
        problem.setProperty("insumoId", ex.getInsumoId());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los datos enviados"
        );
        problem.setTitle("Datos inválidos");
        if (esErrorUnidadMedida(ex)) {
            problem.setProperty("errors", Map.of(
                    "unidadMedida",
                    "Unidad de medida inválida. Valores permitidos: kg, g, L, mL, unidad"
            ));
        } else {
            problem.setDetail("El cuerpo de la solicitud JSON es inválido o tiene un formato incorrecto");
        }
        return problem;
    }

    private boolean esErrorUnidadMedida(Throwable ex) {
        Throwable actual = ex;
        while (actual != null) {
            if (actual instanceof InvalidFormatException invalidFormat
                    && UnidadMedida.class.equals(invalidFormat.getTargetType())) {
                return true;
            }
            if (actual instanceof ValueInstantiationException valueInstantiation
                    && valueInstantiation.getType() != null
                    && UnidadMedida.class.equals(valueInstantiation.getType().getRawClass())) {
                return true;
            }
            if (actual instanceof MismatchedInputException mismatchedInput
                    && UnidadMedida.class.equals(mismatchedInput.getTargetType())) {
                return true;
            }
            String mensaje = actual.getMessage();
            if (mensaje != null && (mensaje.contains("UnidadMedida")
                    || mensaje.contains("Unidad de medida inválida"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
