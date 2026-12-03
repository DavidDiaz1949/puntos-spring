# Servicio de Clientes (simulado)

Este servicio permite consultar los clientes registrados en el programa de fidelización.
Lo usarás durante la prueba práctica. Debe estar corriendo en tu equipo antes de iniciar la sesión.

## Requisitos

- Java 17 o superior
- Maven 3.8 o superior (o tu IDE con soporte para Maven)

## Cómo ejecutarlo

Desde la carpeta del proyecto:

```
mvn spring-boot:run
```

También puedes abrir el proyecto en tu IDE y ejecutar la clase `ClientesMockApplication`.

El servicio queda disponible en `http://localhost:8081`.

## Estructura del proyecto

```
src/main/java/com/empresa/clientesmock/
├── ClientesMockApplication.java   Punto de entrada
├── SimuladorFallas.java           Simulación de demoras y fallas (no modificar)
├── controller/   Endpoints HTTP (ClienteController, PuntosController)
├── service/      Lógica de negocio (ClienteService, PuntosService)
├── repository/   Acceso a datos en memoria (ClienteRepository, CuentaPuntosRepository)
├── model/        Entidades del dominio (Cliente, CuentaPuntos, HistorialCuenta, TipoMovimiento)
├── dto/          Objetos de entrada/salida de la API (SolicitudPuntos, SaldoPuntos, MovimientoPuntos, HistorialPuntos, ErrorRespuesta)
└── exception/    Excepciones y manejador global de errores (ManejadorErrores)
```

## Llamadas disponibles

| Para qué | Llamada |
| --- | --- |
| Buscar un cliente por cédula | `GET /api/clientes/{cedula}` |
| Buscar un cliente por celular | `GET /api/clientes?celular={celular}` |

Ejemplo de respuesta exitosa (`200 OK`):

```json
{
  "cedula": "1010101010",
  "nombre": "Ana María Gómez",
  "celular": "3001234567",
  "email": "ana.gomez@correo.com",
  "estado": "ACTIVO",
  "fechaRegistro": "2023-03-15"
}
```

Si el cliente no existe responde `404 Not Found`:

```json
{ "codigo": "CLIENTE_NO_ENCONTRADO", "mensaje": "No existe un cliente con cédula 123" }
```

## Programa de puntos

Cada cliente tiene una cuenta de puntos (en memoria: se reinicia al reiniciar el servicio).

| Para qué | Llamada |
| --- | --- |
| Consultar saldo | `GET /api/clientes/{cedula}/puntos` |
| Historial de puntos acumulados y redimidos | `GET /api/clientes/{cedula}/puntos/historial` |
| Historial solo de acumulaciones | `GET /api/clientes/{cedula}/puntos/historial?tipo=ACUMULACION` |
| Historial solo de redenciones | `GET /api/clientes/{cedula}/puntos/historial?tipo=REDENCION` |
| Acumular puntos | `POST /api/clientes/{cedula}/puntos/acumular` |
| Redimir puntos | `POST /api/clientes/{cedula}/puntos/redimir` |

Cuerpo de acumular/redimir (`descripcion` es opcional):

```json
{ "puntos": 500, "descripcion": "Compra factura F-123" }
```

Respuesta (`200 OK`):

```json
{
  "id": "c1f0...",
  "cedula": "1010101010",
  "tipo": "ACUMULACION",
  "puntos": 500,
  "descripcion": "Compra factura F-123",
  "saldoResultante": 500,
  "fecha": "2026-12-03T08:30:00-05:00"
}
```

### Historial de puntos

Cada acumulación o redención **exitosa** queda guardada en el historial del cliente. El movimiento se guarda
**después** de validar la `Idempotency-Key` y las reglas de negocio, así que:

- Un reintento con la misma clave **no** agrega un movimiento repetido (ver [Idempotencia](#idempotencia-reintentar-sin-duplicar-puntos)).
- Las operaciones rechazadas (`400`, `404`, `409`, `422`, `503`) **no** quedan en el historial.

Respuesta de `GET /api/clientes/1010101010/puntos/historial` (`200 OK`):

```json
{
  "cedula": "1010101010",
  "nombre": "Ana María Gómez",
  "saldo": 300,
  "totalAcumulado": 500,
  "totalRedimido": 200,
  "filtro": null,
  "movimientos": [
    { "id": "ba35...", "cedula": "1010101010", "tipo": "ACUMULACION", "puntos": 500, "descripcion": "Compra factura F-001", "saldoResultante": 500, "fecha": "2026-12-03T08:30:00-05:00" },
    { "id": "9e7d...", "cedula": "1010101010", "tipo": "REDENCION",   "puntos": 200, "descripcion": "Bono de descuento",    "saldoResultante": 300, "fecha": "2026-12-03T08:31:10-05:00" }
  ]
}
```

- `movimientos` va del más antiguo al más reciente.
- `tipo` es opcional y se escribe en mayúsculas: `ACUMULACION` o `REDENCION`. Filtra solo la lista `movimientos`;
  `saldo`, `totalAcumulado` y `totalRedimido` siempre cuentan todos los movimientos. `filtro` indica el tipo aplicado.
- Un `tipo` distinto responde `400 SOLICITUD_INVALIDA`. Un cliente sin movimientos responde la lista vacía y totales en 0.
- Como las demás llamadas, consulta primero al cliente: puede demorarse o responder `503`.

Reglas:

- `puntos` debe ser un entero entre 1 y 1.000.000.
- Solo los clientes `ACTIVO` pueden acumular o redimir.
- No se puede redimir más del saldo disponible.
- Toda operación consulta primero al cliente, así que también puede demorarse o responder `503`.
  Un `503` nunca aplica la operación.
- Para reintentar sin duplicar puntos, usa la cabecera `Idempotency-Key`
  (ver [Idempotencia](#idempotencia-reintentar-sin-duplicar-puntos)).

Errores (formato `{ "codigo": ..., "mensaje": ... }`):

| HTTP | codigo | Cuándo |
| --- | --- | --- |
| 400 | `PUNTOS_INVALIDOS` | Falta `puntos` o está fuera de rango |
| 400 | `SOLICITUD_INVALIDA` | El cuerpo no es JSON válido o tiene tipos incorrectos, o el `tipo` del historial no es válido |
| 404 | `CLIENTE_NO_ENCONTRADO` | La cédula no existe |
| 409 | `CLAVE_IDEMPOTENCIA_REUTILIZADA` | La misma `Idempotency-Key` se usó con otros datos |
| 422 | `CLIENTE_INACTIVO` | El cliente está inactivo |
| 422 | `SALDO_INSUFICIENTE` | Se intenta redimir más del saldo |
| 503 | `SERVICIO_NO_DISPONIBLE` | Falla simulada del servicio de clientes |

### Idempotencia: reintentar sin duplicar puntos

**El problema.** El servicio a veces tarda hasta 8 segundos. Si quien llama se cansa de esperar y reintenta,
la primera petición puede terminar igual en el servidor, y los puntos se sumarían (o restarían) dos veces.

**La solución.** En `acumular` y `redimir` envía la cabecera `Idempotency-Key` con un identificador único
de la operación de negocio (número de factura, de transacción, un UUID…). El servicio recuerda cada clave
y, si la vuelve a recibir, **no aplica la operación otra vez**: devuelve el mismo movimiento de la primera vez.

```
Idempotency-Key: compra-F-001
```

#### Cómo se comporta

| Situación | Resultado |
| --- | --- |
| Sin cabecera (o vacía) | Cada petición se aplica. Dos envíos = dos movimientos. |
| Clave nueva para ese cliente | Se aplica y la clave queda registrada. |
| Misma clave, mismo tipo y misma cantidad de puntos | `200 OK` con el **movimiento original** (mismo `id`, `fecha` y `saldoResultante`). El saldo no cambia. |
| Misma clave, pero otro tipo (acumular ↔ redimir) u otra cantidad de puntos | `409 CLAVE_IDEMPOTENCIA_REUTILIZADA`. No se aplica nada. |
| La operación falló (`400`, `404`, `422`, `503`) | La clave **no** queda registrada: puedes reintentar con la misma clave. |

Detalles importantes:

- **Una clave por operación, no por cliente.** Cada compra o redención nueva necesita su propia clave.
  Reutilizar `compra-F-001` para otra compra devolverá la compra anterior en vez de sumar puntos.
- **Las claves son por cliente.** La misma clave en dos cédulas distintas son dos operaciones independientes.
- **Solo se comparan el tipo y los puntos.** Si reenvías con la misma clave y otra `descripcion`,
  se devuelve el movimiento original sin error y la descripción nueva se ignora.
- **`saldoResultante` es el de aquel momento**, no el actual. Para el saldo actual usa `GET .../puntos`.
- Distingue mayúsculas de minúsculas (`F-001` ≠ `f-001`). Los espacios al inicio y al final se ignoran.
- Las claves se guardan en memoria junto con los saldos: se pierden al reiniciar el servicio.
- La consulta de saldo y de historial (`GET`) no usa esta cabecera.
- Un reintento con la misma clave no agrega un movimiento nuevo al historial.

#### Pruébalo paso a paso

Con el servicio recién iniciado (saldo 0) y la cédula `1010101010`. Si alguna respuesta es `503`,
repite **el mismo paso**: esa es justamente la situación que la idempotencia resuelve.

En PowerShell usa `curl.exe` y escribe las comillas del JSON como `\"`
(ej. `-d '{\"puntos\": 500}'`). En Git Bash, Linux o Mac los comandos funcionan tal cual.

1. Acumular 500 puntos con la clave `compra-F-001`. Respuesta: `200`, `saldoResultante: 500`.

   ```
   curl -i -X POST http://localhost:8081/api/clientes/1010101010/puntos/acumular -H "Content-Type: application/json" -H "Idempotency-Key: compra-F-001" -d '{"puntos": 500, "descripcion": "Compra factura F-001"}'
   ```

2. Repetir **exactamente** la misma petición (simula un reintento). Respuesta: `200` con el **mismo `id`**
   y `saldoResultante: 500`. No se sumaron otros 500.

3. Repetir con la misma clave pero `"puntos": 900`. Respuesta: `409 CLAVE_IDEMPOTENCIA_REUTILIZADA`.

   ```
   curl -i -X POST http://localhost:8081/api/clientes/1010101010/puntos/acumular -H "Content-Type: application/json" -H "Idempotency-Key: compra-F-001" -d '{"puntos": 900}'
   ```

4. Una compra nueva usa una clave nueva (`compra-F-002`). Respuesta: `200`, `saldoResultante: 800`.

   ```
   curl -i -X POST http://localhost:8081/api/clientes/1010101010/puntos/acumular -H "Content-Type: application/json" -H "Idempotency-Key: compra-F-002" -d '{"puntos": 300}'
   ```

5. Consultar el saldo. Debe ser **800**, no 1300.

   ```
   curl -i http://localhost:8081/api/clientes/1010101010/puntos
   ```

6. Revisar el historial. Debe tener **2** movimientos (500 y 300), aunque se enviaron 4 peticiones de acumulación:
   el reintento del paso 2 y el `409` del paso 3 no quedaron guardados.

   ```
   curl -i http://localhost:8081/api/clientes/1010101010/puntos/historial
   ```

7. Comparar con una petición sin cabecera: si envías dos veces el paso 4 **sin** `Idempotency-Key`,
   cada envío suma 300 y agrega un movimiento al historial.

## Clientes de prueba

| Cédula | Nombre | Celular | Estado |
| --- | --- | --- | --- |
| 1010101010 | Ana María Gómez | 3001234567 | ACTIVO |
| 1020304050 | Carlos Andrés Pérez | 3109876543 | ACTIVO |
| 52345678 | Luz Marina Rodríguez | 3157654321 | ACTIVO |
| 79876543 | Jorge Enrique Martínez | 3201112233 | INACTIVO |
| 1098765432 | Valentina Ríos | 3014445566 | ACTIVO |

## Importante

Como cualquier servicio real, puede presentar demoras o fallas ocasionales.
No modifiques su código ni su configuración durante la prueba.

## Verificación antes de la sesión

Abre en tu navegador o en Postman:

```
http://localhost:8081/api/clientes/1010101010
```

Si ves los datos de Ana María Gómez, todo está listo. Si la primera vez tarda o responde error, inténtalo de nuevo.
