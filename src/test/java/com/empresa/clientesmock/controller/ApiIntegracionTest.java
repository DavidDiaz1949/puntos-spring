package com.empresa.clientesmock.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de los endpoints de punta a punta. El simulador se desactiva solo
 * aquí (propiedad de la prueba) para que los resultados sean deterministas;
 * la configuración real en application.properties no cambia.
 */
@SpringBootTest(properties = "simulador.activo=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ApiIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void consultasDeClientesSiguenFuncionando() throws Exception {
        mvc.perform(get("/api/clientes/1010101010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana María Gómez"))
                .andExpect(jsonPath("$.fechaRegistro").value("2023-03-15"));
        mvc.perform(get("/api/clientes").param("celular", "3109876543"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cedula").value("1020304050"));
        mvc.perform(get("/api/clientes/123"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_NO_ENCONTRADO"))
                .andExpect(jsonPath("$.mensaje").value("No existe un cliente con cédula 123"));
    }

    @Test
    void flujoCompletoDePuntos() throws Exception {
        mvc.perform(post("/api/clientes/1010101010/puntos/acumular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntos\": 500, \"descripcion\": \"Compra\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("ACUMULACION"))
                .andExpect(jsonPath("$.saldoResultante").value(500));

        mvc.perform(post("/api/clientes/1010101010/puntos/redimir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntos\": 120}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoResultante").value(380));

        mvc.perform(get("/api/clientes/1010101010/puntos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(380))
                .andExpect(jsonPath("$.nombre").value("Ana María Gómez"));

        mvc.perform(get("/api/clientes/1010101010/puntos/historial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(380))
                .andExpect(jsonPath("$.totalAcumulado").value(500))
                .andExpect(jsonPath("$.totalRedimido").value(120))
                .andExpect(jsonPath("$.movimientos.length()").value(2))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("ACUMULACION"))
                .andExpect(jsonPath("$.movimientos[1].tipo").value("REDENCION"));

        mvc.perform(get("/api/clientes/1010101010/puntos/historial").param("tipo", "REDENCION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filtro").value("REDENCION"))
                .andExpect(jsonPath("$.movimientos.length()").value(1))
                .andExpect(jsonPath("$.movimientos[0].puntos").value(120));
    }

    @Test
    void historialConTipoInvalidoOClienteInexistente() throws Exception {
        mvc.perform(get("/api/clientes/1010101010/puntos/historial").param("tipo", "OTRO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
        mvc.perform(get("/api/clientes/123/puntos/historial"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_NO_ENCONTRADO"));
    }

    @Test
    void erroresDePuntosTienenFormatoEstandar() throws Exception {
        mvc.perform(post("/api/clientes/1010101010/puntos/redimir")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": 1}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("SALDO_INSUFICIENTE"));

        mvc.perform(post("/api/clientes/79876543/puntos/acumular")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": 1}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_INACTIVO"));

        mvc.perform(post("/api/clientes/123/puntos/acumular")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("CLIENTE_NO_ENCONTRADO"));

        mvc.perform(post("/api/clientes/1010101010/puntos/acumular")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": -3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PUNTOS_INVALIDOS"));

        mvc.perform(post("/api/clientes/1010101010/puntos/acumular")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": \"muchos\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void reintentoConIdempotencyKeyNoDuplica() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/clientes/1010101010/puntos/acumular")
                            .header("Idempotency-Key", "compra-F-123")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\": 100}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.saldoResultante").value(100));
        }
        mvc.perform(get("/api/clientes/1010101010/puntos"))
                .andExpect(jsonPath("$.saldo").value(100));
    }
}
