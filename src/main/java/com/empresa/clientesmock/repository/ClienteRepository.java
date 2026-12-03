package com.empresa.clientesmock.repository;

import com.empresa.clientesmock.model.Cliente;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Fuente de datos de clientes (fija, en memoria). */
@Repository
public class ClienteRepository {

    private static final List<Cliente> CLIENTES = List.of(
            new Cliente("1010101010", "Ana María Gómez", "3001234567", "ana.gomez@correo.com", "ACTIVO", LocalDate.of(2023, 3, 15)),
            new Cliente("1020304050", "Carlos Andrés Pérez", "3109876543", "carlos.perez@correo.com", "ACTIVO", LocalDate.of(2024, 7, 2)),
            new Cliente("52345678", "Luz Marina Rodríguez", "3157654321", "luz.rodriguez@correo.com", "ACTIVO", LocalDate.of(2022, 11, 20)),
            new Cliente("79876543", "Jorge Enrique Martínez", "3201112233", "jorge.martinez@correo.com", "INACTIVO", LocalDate.of(2021, 5, 8)),
            new Cliente("1098765432", "Valentina Ríos", "3014445566", "valentina.rios@correo.com", "ACTIVO", LocalDate.of(2025, 1, 30))
    );

    public Optional<Cliente> buscarPorCedula(String cedula) {
        return CLIENTES.stream().filter(c -> c.cedula().equals(cedula)).findFirst();
    }

    public Optional<Cliente> buscarPorCelular(String celular) {
        return CLIENTES.stream().filter(c -> c.celular().equals(celular)).findFirst();
    }
}
