package com.empresa.clientesmock.dto;

import com.empresa.clientesmock.model.TipoMovimiento;

import java.time.OffsetDateTime;

/** Movimiento registrado en la cuenta de puntos de un cliente. */
public record MovimientoPuntos(
        String id,
        String cedula,
        TipoMovimiento tipo,
        int puntos,
        String descripcion,
        long saldoResultante,
        OffsetDateTime fecha
) {
}
