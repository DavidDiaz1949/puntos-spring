package com.empresa.clientesmock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Simula el comportamiento de un servicio real: a veces responde lento
 * y a veces no está disponible.
 */
@Component
public class SimuladorFallas {

    private final boolean activo;
    private final double probabilidadDemora;
    private final double probabilidadError;
    private final long demoraMinimaMs;
    private final long demoraMaximaMs;

    public SimuladorFallas(
            @Value("${simulador.activo:true}") boolean activo,
            @Value("${simulador.probabilidad-demora:0.25}") double probabilidadDemora,
            @Value("${simulador.probabilidad-error:0.15}") double probabilidadError,
            @Value("${simulador.demora-minima-ms:3000}") long demoraMinimaMs,
            @Value("${simulador.demora-maxima-ms:8000}") long demoraMaximaMs) {
        this.activo = activo;
        this.probabilidadDemora = probabilidadDemora;
        this.probabilidadError = probabilidadError;
        this.demoraMinimaMs = demoraMinimaMs;
        this.demoraMaximaMs = demoraMaximaMs;
    }

    public void aplicar() {
        if (!activo) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (random.nextDouble() < probabilidadError) {
            throw new ServicioNoDisponibleException();
        }

        if (random.nextDouble() < probabilidadDemora) {
            long demora = random.nextLong(demoraMinimaMs, demoraMaximaMs + 1);
            try {
                Thread.sleep(demora);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static class ServicioNoDisponibleException extends RuntimeException {
        public ServicioNoDisponibleException() {
            super("Servicio de Clientes temporalmente no disponible");
        }
    }
}
