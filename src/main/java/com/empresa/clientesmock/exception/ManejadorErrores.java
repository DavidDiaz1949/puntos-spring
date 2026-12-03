package com.empresa.clientesmock.exception;

import com.empresa.clientesmock.SimuladorFallas;
import com.empresa.clientesmock.dto.ErrorRespuesta;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Traduce las excepciones del servicio a respuestas HTTP con formato {codigo, mensaje}. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ClienteNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> clienteNoEncontrado(ClienteNoEncontradoException e) {
        return respuesta(HttpStatus.NOT_FOUND, "CLIENTE_NO_ENCONTRADO", e.getMessage());
    }

    @ExceptionHandler(SimuladorFallas.ServicioNoDisponibleException.class)
    public ResponseEntity<ErrorRespuesta> servicioNoDisponible(SimuladorFallas.ServicioNoDisponibleException e) {
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, "SERVICIO_NO_DISPONIBLE", e.getMessage());
    }

    @ExceptionHandler(OperacionPuntosException.class)
    public ResponseEntity<ErrorRespuesta> operacionPuntos(OperacionPuntosException e) {
        return respuesta(e.getStatus(), e.getCodigo(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> cuerpoInvalido(HttpMessageNotReadableException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA",
                "El cuerpo de la solicitud no es un JSON válido o tiene tipos incorrectos");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuesta> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA",
                "Valor inválido para el parámetro '" + e.getName() + "': " + e.getValue());
    }

    private static ResponseEntity<ErrorRespuesta> respuesta(HttpStatus status, String codigo, String mensaje) {
        return ResponseEntity.status(status).body(new ErrorRespuesta(codigo, mensaje));
    }
}
