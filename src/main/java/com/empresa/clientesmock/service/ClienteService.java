package com.empresa.clientesmock.service;

import com.empresa.clientesmock.SimuladorFallas;
import com.empresa.clientesmock.exception.ClienteNoEncontradoException;
import com.empresa.clientesmock.model.Cliente;
import com.empresa.clientesmock.repository.ClienteRepository;
import org.springframework.stereotype.Service;

/**
 * Lógica de consulta de clientes. Cada consulta pasa por el {@link SimuladorFallas},
 * por lo que puede demorarse o fallar con
 * {@link SimuladorFallas.ServicioNoDisponibleException}.
 */
@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final SimuladorFallas simulador;

    public ClienteService(ClienteRepository clienteRepository, SimuladorFallas simulador) {
        this.clienteRepository = clienteRepository;
        this.simulador = simulador;
    }

    /** Busca un cliente por su número de cédula o lanza {@link ClienteNoEncontradoException}. */
    public Cliente buscarPorCedula(String cedula) {
        simulador.aplicar();
        return clienteRepository.buscarPorCedula(cedula)
                .orElseThrow(() -> new ClienteNoEncontradoException("No existe un cliente con cédula " + cedula));
    }

    /** Busca un cliente por su número de celular o lanza {@link ClienteNoEncontradoException}. */
    public Cliente buscarPorCelular(String celular) {
        simulador.aplicar();
        return clienteRepository.buscarPorCelular(celular)
                .orElseThrow(() -> new ClienteNoEncontradoException("No existe un cliente con celular " + celular));
    }
}
