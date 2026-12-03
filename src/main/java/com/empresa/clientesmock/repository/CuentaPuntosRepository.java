package com.empresa.clientesmock.repository;

import com.empresa.clientesmock.model.CuentaPuntos;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Almacén en memoria de las cuentas de puntos. Se pierde al reiniciar el servicio. */
@Repository
public class CuentaPuntosRepository {

    private final Map<String, CuentaPuntos> cuentas = new ConcurrentHashMap<>();

    public Optional<CuentaPuntos> buscar(String cedula) {
        return Optional.ofNullable(cuentas.get(cedula));
    }

    /** Devuelve la cuenta del cliente, creándola de forma atómica si aún no existe. */
    public CuentaPuntos obtenerOCrear(String cedula) {
        return cuentas.computeIfAbsent(cedula, CuentaPuntos::new);
    }
}
