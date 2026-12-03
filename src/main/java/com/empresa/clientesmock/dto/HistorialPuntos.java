package com.empresa.clientesmock.dto;

import com.empresa.clientesmock.model.TipoMovimiento;

import java.util.List;

/**
 * Historial de puntos de un cliente.
 *
 * @param saldo          saldo disponible actual
 * @param totalAcumulado suma de todos los puntos acumulados (no depende del filtro)
 * @param totalRedimido  suma de todos los puntos redimidos (no depende del filtro)
 * @param filtro         tipo de movimiento solicitado, o {@code null} si se piden todos
 * @param movimientos    movimientos del más antiguo al más reciente, según el filtro
 */
public record HistorialPuntos(
        String cedula,
        String nombre,
        long saldo,
        long totalAcumulado,
        long totalRedimido,
        TipoMovimiento filtro,
        List<MovimientoPuntos> movimientos
) {
}
