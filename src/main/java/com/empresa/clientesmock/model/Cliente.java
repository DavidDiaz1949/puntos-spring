package com.empresa.clientesmock.model;

import java.time.LocalDate;

/**
 * Cliente registrado en el programa de fidelización.
 * estado puede ser ACTIVO o INACTIVO.
 */
public record Cliente(
        String cedula,
        String nombre,
        String celular,
        String email,
        String estado,
        LocalDate fechaRegistro
) {
}
