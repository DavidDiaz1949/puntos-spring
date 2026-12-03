package com.empresa.clientesmock.exception;

/** Se lanza cuando no existe un cliente con el criterio de búsqueda indicado. */
public class ClienteNoEncontradoException extends RuntimeException {

    public ClienteNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
