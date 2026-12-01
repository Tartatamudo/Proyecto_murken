package com.murken.erp.barriles.web;

import com.murken.erp.barriles.domain.BarrilStockNotFoundException;
import com.murken.erp.barriles.domain.BarrilesInsuficientesException;
import com.murken.erp.barriles.domain.CapacidadBarril;
import com.murken.erp.barriles.domain.CervezaInactivaBarrilException;
import com.murken.erp.barriles.domain.EmbarriladoNotFoundException;
import com.murken.erp.barriles.domain.EmbarriladoYaAnuladoException;
import com.murken.erp.cervezas.domain.CervezaNotFoundException;
import com.murken.erp.cervezas.domain.StockLitrosInsuficienteException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.ValueInstantiationException;

@RestControllerAdvice(assignableTypes = BarrilController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BarrilExceptionHandler {

    @ExceptionHandler(EmbarriladoNotFoundException.class)
    public ProblemDetail handleEmbarriladoNotFound(EmbarriladoNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Embarrilado no encontrado");
        return problem;
    }

    @ExceptionHandler(BarrilStockNotFoundException.class)
    public ProblemDetail handleBarrilStockNotFound(BarrilStockNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Stock de barriles no encontrado");
        return problem;
    }

    @ExceptionHandler(CervezaNotFoundException.class)
    public ProblemDetail handleCervezaNotFound(CervezaNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Cerveza no encontrada");
        return problem;
    }

    @ExceptionHandler(CervezaInactivaBarrilException.class)
    public ProblemDetail handleCervezaInactiva(CervezaInactivaBarrilException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Cerveza inactiva");
        problem.setProperty("cervezaId", ex.getCervezaId());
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

    @ExceptionHandler(BarrilesInsuficientesException.class)
    public ProblemDetail handleBarrilesInsuficientes(BarrilesInsuficientesException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Stock de barriles insuficiente");
        problem.setProperty("cervezaId", ex.getCervezaId());
        problem.setProperty("capacidadLitros", ex.getCapacidadLitros().getLitros());
        problem.setProperty("disponibles", ex.getDisponibles());
        problem.setProperty("solicitados", ex.getSolicitados());
        return problem;
    }

    @ExceptionHandler(EmbarriladoYaAnuladoException.class)
    public ProblemDetail handleEmbarriladoYaAnulado(EmbarriladoYaAnuladoException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Embarrilado ya anulado");
        problem.setProperty("embarriladoId", ex.getEmbarriladoId());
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
                "Error de validación en los datos enviados"
        );
        problem.setTitle("Datos inválidos");
        if (esErrorCapacidadBarril(ex)) {
            String mensaje = "Capacidad de barril inválida. Valores permitidos: 20, 30, 50";
            problem.setDetail(mensaje);
            problem.setProperty("errors", Map.of("capacidadLitros", mensaje));
        } else {
            problem.setDetail("El cuerpo de la solicitud JSON es inválido o tiene un formato incorrecto");
        }
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Solicitud inválida");
        return problem;
    }

    private static boolean esErrorCapacidadBarril(Throwable ex) {
        Throwable actual = ex;
        while (actual != null) {
            if (actual instanceof InvalidFormatException invalidFormat
                    && CapacidadBarril.class.equals(invalidFormat.getTargetType())) {
                return true;
            }
            if (actual instanceof ValueInstantiationException valueInstantiation
                    && valueInstantiation.getType() != null
                    && CapacidadBarril.class.equals(valueInstantiation.getType().getRawClass())) {
                return true;
            }
            if (actual instanceof MismatchedInputException mismatchedInput
                    && CapacidadBarril.class.equals(mismatchedInput.getTargetType())) {
                return true;
            }
            String mensaje = actual.getMessage();
            if (mensaje != null && (mensaje.contains("CapacidadBarril")
                    || mensaje.contains("Capacidad de barril inválida"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
