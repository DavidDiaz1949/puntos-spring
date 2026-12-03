package com.empresa.clientesmock.model;

import com.empresa.clientesmock.dto.MovimientoPuntos;
import com.empresa.clientesmock.exception.OperacionPuntosException;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cuenta de puntos de un cliente (en memoria): saldo, totales e historial de movimientos.
 * Todas las operaciones son sincronizadas para que acumulaciones y redenciones concurrentes
 * no corrompan el saldo, no permitan redimir más de lo disponible y no dupliquen el historial.
 */
public class CuentaPuntos {

    private final String cedula;
    private long saldo;
    private long totalAcumulado;
    private long totalRedimido;
    private final List<MovimientoPuntos> historial = new ArrayList<>();
    private final Map<String, MovimientoPuntos> movimientosPorClave = new HashMap<>();

    public CuentaPuntos(String cedula) {
        this.cedula = cedula;
    }

    public synchronized long saldo() {
        return saldo;
    }

    /** Devuelve saldo, totales e historial (del más antiguo al más reciente) en una sola lectura consistente. */
    public synchronized HistorialCuenta historial() {
        return new HistorialCuenta(saldo, totalAcumulado, totalRedimido, List.copyOf(historial));
    }

    /**
     * Registra una acumulación o redención. El orden de los pasos es importante:
     * <ol>
     *   <li>Se valida la clave de idempotencia. Si ya se usó con los mismos datos se devuelve el
     *       movimiento original y <b>no</b> se guarda nada nuevo en el historial.</li>
     *   <li>Se validan las reglas de negocio (saldo suficiente). Si fallan, no se guarda nada.</li>
     *   <li>Se aplica el movimiento al saldo y los totales.</li>
     *   <li>Se guarda el movimiento en el historial.</li>
     *   <li>Se asocia la clave de idempotencia al movimiento guardado.</li>
     * </ol>
     * Todo ocurre dentro del mismo bloqueo, por lo que dos reintentos simultáneos con la misma
     * clave producen un único movimiento en el historial.
     */
    public synchronized MovimientoPuntos registrar(TipoMovimiento tipo, int puntos, String descripcion, String claveIdempotencia) {
        // 1. Idempotencia
        if (claveIdempotencia != null) {
            MovimientoPuntos previo = movimientosPorClave.get(claveIdempotencia);
            if (previo != null) {
                if (previo.tipo() != tipo || previo.puntos() != puntos) {
                    throw new OperacionPuntosException(HttpStatus.CONFLICT, "CLAVE_IDEMPOTENCIA_REUTILIZADA",
                            "La clave de idempotencia ya se usó para una operación distinta");
                }
                return previo;
            }
        }

        // 2. Reglas de negocio
        if (tipo == TipoMovimiento.REDENCION && puntos > saldo) {
            throw new OperacionPuntosException(HttpStatus.UNPROCESSABLE_ENTITY, "SALDO_INSUFICIENTE",
                    "Saldo insuficiente: disponible " + saldo + ", solicitado " + puntos);
        }

        // 3. Aplicar al saldo y totales
        if (tipo == TipoMovimiento.ACUMULACION) {
            saldo += puntos;
            totalAcumulado += puntos;
        } else {
            saldo -= puntos;
            totalRedimido += puntos;
        }

        // 4. Guardar en el historial
        MovimientoPuntos movimiento = new MovimientoPuntos(
                UUID.randomUUID().toString(), cedula, tipo, puntos, descripcion, saldo, OffsetDateTime.now());
        historial.add(movimiento);

        // 5. Registrar la clave de idempotencia
        if (claveIdempotencia != null) {
            movimientosPorClave.put(claveIdempotencia, movimiento);
        }
        return movimiento;
    }
}
