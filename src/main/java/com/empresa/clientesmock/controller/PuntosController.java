package com.empresa.clientesmock.controller;

import com.empresa.clientesmock.dto.HistorialPuntos;
import com.empresa.clientesmock.dto.MovimientoPuntos;
import com.empresa.clientesmock.dto.SaldoPuntos;
import com.empresa.clientesmock.dto.SolicitudPuntos;
import com.empresa.clientesmock.model.TipoMovimiento;
import com.empresa.clientesmock.service.PuntosService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints del programa de puntos, anidados bajo el cliente.
 * La lógica vive en {@link PuntosService}.
 */
@RestController
@RequestMapping("/api/clientes/{cedula}/puntos")
public class PuntosController {

    static final String CABECERA_IDEMPOTENCIA = "Idempotency-Key";

    private final PuntosService puntosService;

    public PuntosController(PuntosService puntosService) {
        this.puntosService = puntosService;
    }

    /** Consulta el saldo de puntos disponible del cliente. */
    @GetMapping
    public SaldoPuntos consultarSaldo(@PathVariable String cedula) {
        return puntosService.consultarSaldo(cedula);
    }

    /**
     * Historial de puntos acumulados y redimidos del cliente, con totales.
     * Con {@code ?tipo=ACUMULACION} o {@code ?tipo=REDENCION} filtra los movimientos listados.
     */
    @GetMapping("/historial")
    public HistorialPuntos consultarHistorial(@PathVariable String cedula,
                                              @RequestParam(required = false) TipoMovimiento tipo) {
        return puntosService.consultarHistorial(cedula, tipo);
    }

    /** Acumula puntos en la cuenta del cliente. */
    @PostMapping("/acumular")
    public MovimientoPuntos acumular(@PathVariable String cedula,
                                     @RequestBody SolicitudPuntos solicitud,
                                     @RequestHeader(name = CABECERA_IDEMPOTENCIA, required = false) String claveIdempotencia) {
        return puntosService.acumular(cedula, solicitud, claveIdempotencia);
    }

    /** Redime puntos de la cuenta del cliente. */
    @PostMapping("/redimir")
    public MovimientoPuntos redimir(@PathVariable String cedula,
                                    @RequestBody SolicitudPuntos solicitud,
                                    @RequestHeader(name = CABECERA_IDEMPOTENCIA, required = false) String claveIdempotencia) {
        return puntosService.redimir(cedula, solicitud, claveIdempotencia);
    }
}
