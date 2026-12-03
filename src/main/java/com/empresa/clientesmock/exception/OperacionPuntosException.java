package com.empresa.clientesmock.exception;

import org.springframework.http.HttpStatus;

/** Error de negocio en una operación de puntos, con su código y estado HTTP. */
public class OperacionPuntosException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public OperacionPuntosException(HttpStatus status, String codigo, String mensaje) {
        super(mensaje);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCodigo() {
        return codigo;
    }
}
