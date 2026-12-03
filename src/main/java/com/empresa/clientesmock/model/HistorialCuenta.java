package com.empresa.clientesmock.model;

import com.empresa.clientesmock.dto.MovimientoPuntos;

import java.util.List;

/**
 * Foto consistente de una cuenta de puntos: saldo, totales e historial
 * leídos en el mismo instante.
 */
public record HistorialCuenta(
        long saldo,
        long totalAcumulado,
        long totalRedimido,
        List<MovimientoPuntos> movimientos
) {

    public static final HistorialCuenta VACIO = new HistorialCuenta(0, 0, 0, List.of());
}
