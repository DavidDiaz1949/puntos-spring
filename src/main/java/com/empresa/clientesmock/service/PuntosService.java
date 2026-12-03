package com.empresa.clientesmock.service;

import com.empresa.clientesmock.dto.HistorialPuntos;
import com.empresa.clientesmock.dto.MovimientoPuntos;
import com.empresa.clientesmock.dto.SaldoPuntos;
import com.empresa.clientesmock.dto.SolicitudPuntos;
import com.empresa.clientesmock.exception.OperacionPuntosException;
import com.empresa.clientesmock.model.Cliente;
import com.empresa.clientesmock.model.CuentaPuntos;
import com.empresa.clientesmock.model.HistorialCuenta;
import com.empresa.clientesmock.model.TipoMovimiento;
import com.empresa.clientesmock.repository.CuentaPuntosRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lógica del programa de puntos: acumular, redimir y consultar saldo y movimientos.
 * <p>
 * Toda operación valida primero que el cliente exista usando {@link ClienteService},
 * por lo que hereda las demoras y fallas del {@code SimuladorFallas}. La falla ocurre
 * antes de tocar el saldo, así que un 503 nunca deja una operación a medias.
 */
@Service
public class PuntosService {

    public static final String ESTADO_ACTIVO = "ACTIVO";
    public static final int MAXIMO_PUNTOS_POR_OPERACION = 1_000_000;

    private final ClienteService clienteService;
    private final CuentaPuntosRepository cuentaPuntosRepository;

    public PuntosService(ClienteService clienteService, CuentaPuntosRepository cuentaPuntosRepository) {
        this.clienteService = clienteService;
        this.cuentaPuntosRepository = cuentaPuntosRepository;
    }

    public SaldoPuntos consultarSaldo(String cedula) {
        Cliente cliente = clienteService.buscarPorCedula(cedula);
        long saldo = cuentaPuntosRepository.buscar(cliente.cedula()).map(CuentaPuntos::saldo).orElse(0L);
        return new SaldoPuntos(cliente.cedula(), cliente.nombre(), cliente.estado(), saldo);
    }

    /**
     * Historial de puntos del cliente con sus totales.
     *
     * @param tipo si no es {@code null}, solo se listan los movimientos de ese tipo;
     *             los totales y el saldo siempre consideran todos los movimientos
     */
    public HistorialPuntos consultarHistorial(String cedula, TipoMovimiento tipo) {
        Cliente cliente = clienteService.buscarPorCedula(cedula);
        HistorialCuenta historial = cuentaPuntosRepository.buscar(cliente.cedula())
                .map(CuentaPuntos::historial)
                .orElse(HistorialCuenta.VACIO);

        List<MovimientoPuntos> movimientos = tipo == null
                ? historial.movimientos()
                : historial.movimientos().stream().filter(m -> m.tipo() == tipo).toList();

        return new HistorialPuntos(cliente.cedula(), cliente.nombre(), historial.saldo(),
                historial.totalAcumulado(), historial.totalRedimido(), tipo, movimientos);
    }

    public MovimientoPuntos acumular(String cedula, SolicitudPuntos solicitud, String claveIdempotencia) {
        return registrar(cedula, TipoMovimiento.ACUMULACION, solicitud, claveIdempotencia);
    }

    public MovimientoPuntos redimir(String cedula, SolicitudPuntos solicitud, String claveIdempotencia) {
        return registrar(cedula, TipoMovimiento.REDENCION, solicitud, claveIdempotencia);
    }

    private MovimientoPuntos registrar(String cedula, TipoMovimiento tipo, SolicitudPuntos solicitud, String claveIdempotencia) {
        // Se valida la solicitud antes de consultar al cliente para no gastar una llamada inestable en datos inválidos.
        int puntos = validarPuntos(solicitud);
        String descripcion = normalizar(solicitud.descripcion());
        String clave = normalizar(claveIdempotencia);

        Cliente cliente = clienteService.buscarPorCedula(cedula);
        if (!ESTADO_ACTIVO.equals(cliente.estado())) {
            throw new OperacionPuntosException(HttpStatus.UNPROCESSABLE_ENTITY, "CLIENTE_INACTIVO",
                    "El cliente con cédula " + cliente.cedula() + " está inactivo y no puede operar puntos");
        }

        return cuentaPuntosRepository.obtenerOCrear(cliente.cedula()).registrar(tipo, puntos, descripcion, clave);
    }

    private static int validarPuntos(SolicitudPuntos solicitud) {
        if (solicitud == null || solicitud.puntos() == null) {
            throw new OperacionPuntosException(HttpStatus.BAD_REQUEST, "PUNTOS_INVALIDOS",
                    "Debe indicar la cantidad de puntos");
        }
        int puntos = solicitud.puntos();
        if (puntos <= 0 || puntos > MAXIMO_PUNTOS_POR_OPERACION) {
            throw new OperacionPuntosException(HttpStatus.BAD_REQUEST, "PUNTOS_INVALIDOS",
                    "Los puntos deben ser un entero entre 1 y " + MAXIMO_PUNTOS_POR_OPERACION);
        }
        return puntos;
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
