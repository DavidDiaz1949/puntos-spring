package com.empresa.clientesmock.service;

import com.empresa.clientesmock.dto.HistorialPuntos;
import com.empresa.clientesmock.dto.MovimientoPuntos;
import com.empresa.clientesmock.dto.SolicitudPuntos;
import com.empresa.clientesmock.exception.OperacionPuntosException;
import com.empresa.clientesmock.model.Cliente;
import com.empresa.clientesmock.model.TipoMovimiento;
import com.empresa.clientesmock.repository.CuentaPuntosRepository;
import com.empresa.clientesmock.exception.ClienteNoEncontradoException;
import com.empresa.clientesmock.SimuladorFallas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PuntosServiceTest {

    private static final Cliente ACTIVO = new Cliente("1010101010", "Ana María Gómez", "3001234567",
            "ana.gomez@correo.com", "ACTIVO", LocalDate.of(2023, 3, 15));
    private static final Cliente INACTIVO = new Cliente("79876543", "Jorge Enrique Martínez", "3201112233",
            "jorge.martinez@correo.com", "INACTIVO", LocalDate.of(2021, 5, 8));

    private ClienteService clienteService;
    private PuntosService puntosService;

    @BeforeEach
    void setUp() {
        clienteService = mock(ClienteService.class);
        when(clienteService.buscarPorCedula(ACTIVO.cedula())).thenReturn(ACTIVO);
        when(clienteService.buscarPorCedula(INACTIVO.cedula())).thenReturn(INACTIVO);
        puntosService = new PuntosService(clienteService, new CuentaPuntosRepository());
    }

    @Test
    void saldoInicialEsCero() {
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isZero();
        HistorialPuntos historial = puntosService.consultarHistorial(ACTIVO.cedula(), null);
        assertThat(historial.movimientos()).isEmpty();
        assertThat(historial.totalAcumulado()).isZero();
        assertThat(historial.totalRedimido()).isZero();
    }

    @Test
    void acumularYRedimirActualizanSaldoEHistorial() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(500, "Compra"), null);
        MovimientoPuntos redencion = puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(200, "Bono"), null);

        assertThat(redencion.tipo()).isEqualTo(TipoMovimiento.REDENCION);
        assertThat(redencion.saldoResultante()).isEqualTo(300);
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isEqualTo(300);

        HistorialPuntos historial = puntosService.consultarHistorial(ACTIVO.cedula(), null);
        assertThat(historial.movimientos())
                .extracting(MovimientoPuntos::tipo)
                .containsExactly(TipoMovimiento.ACUMULACION, TipoMovimiento.REDENCION);
        assertThat(historial.saldo()).isEqualTo(300);
        assertThat(historial.totalAcumulado()).isEqualTo(500);
        assertThat(historial.totalRedimido()).isEqualTo(200);
    }

    @Test
    void historialFiltraPorTipoSinAlterarTotales() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(500, null), null);
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), null);
        puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(200, null), null);

        HistorialPuntos acumulados = puntosService.consultarHistorial(ACTIVO.cedula(), TipoMovimiento.ACUMULACION);
        assertThat(acumulados.filtro()).isEqualTo(TipoMovimiento.ACUMULACION);
        assertThat(acumulados.movimientos()).extracting(MovimientoPuntos::puntos).containsExactly(500, 100);
        assertThat(acumulados.totalAcumulado()).isEqualTo(600);
        assertThat(acumulados.totalRedimido()).isEqualTo(200);

        HistorialPuntos redimidos = puntosService.consultarHistorial(ACTIVO.cedula(), TipoMovimiento.REDENCION);
        assertThat(redimidos.movimientos()).extracting(MovimientoPuntos::puntos).containsExactly(200);
    }

    @Test
    void reintentosConMismaClaveNoDuplicanElHistorial() {
        for (int i = 0; i < 3; i++) {
            puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(500, null), "compra-1");
            puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(200, null), "redencion-1");
        }

        HistorialPuntos historial = puntosService.consultarHistorial(ACTIVO.cedula(), null);
        assertThat(historial.movimientos()).hasSize(2);
        assertThat(historial.totalAcumulado()).isEqualTo(500);
        assertThat(historial.totalRedimido()).isEqualTo(200);
        assertThat(historial.saldo()).isEqualTo(300);
    }

    @Test
    void operacionesRechazadasNoQuedanEnElHistorial() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), "compra-1");
        assertThatThrownBy(() -> puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(999, null), "compra-1"))
                .isInstanceOf(OperacionPuntosException.class);
        assertThatThrownBy(() -> puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(500, null), null))
                .isInstanceOf(OperacionPuntosException.class);

        HistorialPuntos historial = puntosService.consultarHistorial(ACTIVO.cedula(), null);
        assertThat(historial.movimientos()).hasSize(1);
        assertThat(historial.totalRedimido()).isZero();
    }

    @Test
    void reintentosConcurrentesConMismaClaveGuardanUnSoloMovimiento() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<MovimientoPuntos>> tareas = new java.util.ArrayList<>();
            for (int i = 0; i < 40; i++) {
                tareas.add(pool.submit(() ->
                        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(50, null), "compra-concurrente")));
            }
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (Future<MovimientoPuntos> tarea : tareas) {
                ids.add(tarea.get(10, TimeUnit.SECONDS).id());
            }
            assertThat(ids).hasSize(1);
        } finally {
            pool.shutdownNow();
        }

        HistorialPuntos historial = puntosService.consultarHistorial(ACTIVO.cedula(), null);
        assertThat(historial.movimientos()).hasSize(1);
        assertThat(historial.saldo()).isEqualTo(50);
    }

    @Test
    void redimirMasDelSaldoFallaSinCambiarElSaldo() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), null);

        assertThatThrownBy(() -> puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(101, null), null))
                .isInstanceOf(OperacionPuntosException.class)
                .extracting("codigo").isEqualTo("SALDO_INSUFICIENTE");
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isEqualTo(100);
    }

    @Test
    void puntosInvalidosSeRechazanSinConsultarAlCliente() {
        for (SolicitudPuntos invalida : List.of(new SolicitudPuntos(null, null), new SolicitudPuntos(0, null),
                new SolicitudPuntos(-5, null), new SolicitudPuntos(PuntosService.MAXIMO_PUNTOS_POR_OPERACION + 1, null))) {
            assertThatThrownBy(() -> puntosService.acumular(ACTIVO.cedula(), invalida, null))
                    .isInstanceOf(OperacionPuntosException.class)
                    .extracting("codigo").isEqualTo("PUNTOS_INVALIDOS");
        }
        verify(clienteService, never()).buscarPorCedula(anyString());
    }

    @Test
    void clienteInactivoNoPuedeOperar() {
        assertThatThrownBy(() -> puntosService.acumular(INACTIVO.cedula(), new SolicitudPuntos(10, null), null))
                .isInstanceOf(OperacionPuntosException.class)
                .extracting("codigo").isEqualTo("CLIENTE_INACTIVO");
    }

    @Test
    void clienteInexistentePropagaNoEncontrado() {
        when(clienteService.buscarPorCedula("123")).thenThrow(new ClienteNoEncontradoException("No existe"));

        assertThatThrownBy(() -> puntosService.acumular("123", new SolicitudPuntos(10, null), null))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void fallaDelServicioDeClientesNoAplicaLaOperacion() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), null);
        when(clienteService.buscarPorCedula(ACTIVO.cedula()))
                .thenThrow(new SimuladorFallas.ServicioNoDisponibleException())
                .thenReturn(ACTIVO);

        assertThatThrownBy(() -> puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(50, null), null))
                .isInstanceOf(SimuladorFallas.ServicioNoDisponibleException.class);
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isEqualTo(100);
    }

    @Test
    void reintentoConMismaClaveNoDuplicaPuntos() {
        MovimientoPuntos primero = puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), "clave-1");
        MovimientoPuntos reintento = puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), "clave-1");

        assertThat(reintento).isEqualTo(primero);
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isEqualTo(100);
    }

    @Test
    void claveReutilizadaConOtrosDatosEsConflicto() {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), "clave-1");

        assertThatThrownBy(() -> puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(999, null), "clave-1"))
                .isInstanceOf(OperacionPuntosException.class)
                .extracting("codigo").isEqualTo("CLAVE_IDEMPOTENCIA_REUTILIZADA");
    }

    @Test
    void redencionesConcurrentesNuncaDejanSaldoNegativo() throws Exception {
        puntosService.acumular(ACTIVO.cedula(), new SolicitudPuntos(100, null), null);
        AtomicInteger exitosas = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> tareas = new java.util.ArrayList<>();
            for (int i = 0; i < 50; i++) {
                tareas.add(pool.submit(() -> {
                    try {
                        puntosService.redimir(ACTIVO.cedula(), new SolicitudPuntos(10, null), null);
                        exitosas.incrementAndGet();
                    } catch (OperacionPuntosException ignorada) {
                        // saldo insuficiente: esperado para las que llegan tarde
                    }
                }));
            }
            for (Future<?> tarea : tareas) {
                tarea.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(exitosas.get()).isEqualTo(10);
        assertThat(puntosService.consultarSaldo(ACTIVO.cedula()).saldo()).isZero();
    }
}
