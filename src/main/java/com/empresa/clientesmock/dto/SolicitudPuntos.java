package com.empresa.clientesmock.dto;

/**
 * Cuerpo de las solicitudes de acumulación y redención.
 *
 * @param puntos      cantidad de puntos, entero mayor que cero
 * @param descripcion texto libre opcional (ej. "Compra factura F-123")
 */
public record SolicitudPuntos(
        Integer puntos,
        String descripcion
) {
}
