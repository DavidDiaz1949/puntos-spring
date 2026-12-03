package com.empresa.clientesmock.dto;

/** Saldo de puntos disponible de un cliente. */
public record SaldoPuntos(
        String cedula,
        String nombre,
        String estado,
        long saldo
) {
}
