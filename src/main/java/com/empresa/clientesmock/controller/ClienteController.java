package com.empresa.clientesmock.controller;

import com.empresa.clientesmock.model.Cliente;
import com.empresa.clientesmock.service.ClienteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de consulta de clientes. La lógica vive en {@link ClienteService}. */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    /** Busca un cliente por su número de cédula. */
    @GetMapping("/{cedula}")
    public Cliente buscarPorCedula(@PathVariable String cedula) {
        return clienteService.buscarPorCedula(cedula);
    }

    /** Busca un cliente por su número de celular. */
    @GetMapping
    public Cliente buscarPorCelular(@RequestParam String celular) {
        return clienteService.buscarPorCelular(celular);
    }
}
