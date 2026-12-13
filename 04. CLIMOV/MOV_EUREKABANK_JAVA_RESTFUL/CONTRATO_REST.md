# Contrato REST que consume el cliente móvil

El cliente móvil implementa las mismas operaciones del ERS (RNF-001) y del ECUD que el cliente SOAP (`TI.1.1/04. CLIMOV/MOV_EUREKABANK_JAVA_SOAP/CONTRATO_SOAP.md`), expuestas como recursos REST. Este documento fija las rutas, los campos del cuerpo y los campos de respuesta que lee el cliente, para que el servidor los publique igual.

- URL base: `http://<IP>:8080/WS_EUREKABANK_JAVA_RESTFul/api/` (`@ApplicationPath("api")`), que se configura en `gradle.properties` (`servidor=...`).
- Las rutas usan los nombres de operación del ERS (los mismos que en SOAP). Así no chocan con las rutas anteriores del servidor (`Movimiento/deposito`, `retiro`, `transferencia` y `POST Login`), que siguen existiendo con su cuerpo original (`cuentaOrigen`, `cuentaDestino`, `valor`).
- Todas las operaciones son `POST` con cuerpo JSON (`Content-Type: application/json`). El token viaja como campo `token` dentro del cuerpo, igual que en los servidores actuales.
- Todas las respuestas llevan `estado` y `mensaje`. `estado` puede ser texto (`"OK"`/`"ERROR"`) o el número del enum (`0` = OK, `1` = ERROR), como lo serializa .NET sin `JsonStringEnumConverter`.
- El cliente lee los campos por nombre sin distinguir mayúsculas (`numeroCuenta` o `NumeroCuenta`) y sin importar el nivel de anidamiento.
- Se puede responder con cualquier código HTTP (por ejemplo 401 o 400) siempre que el cuerpo traiga `estado` y `mensaje`. Un 4xx/5xx sin ese cuerpo se muestra como "El servidor no pudo procesar la solicitud (HTTP nnn)".

## Recurso `Login`

| Ruta | Cuerpo | Campos de respuesta si `estado = OK` |
|---|---|---|
| `POST Login/loginEmpleado` | `usuario`, `clave` | `token`, `perfil` (`EMPLEADO`), `nombre` |
| `POST Login/loginCliente` | `cuenta`, `clave` | `token`, `perfil` (`CLIENTE`), `nombre` (titular) |
| `POST Login/logout` | `token` | — |

## Recurso `Movimiento`

| Ruta | Cuerpo | Campos de respuesta si `estado = OK` |
|---|---|---|
| `POST Movimiento/consultarMovimientos` | `token`, `cuenta` | `cuenta`: { `numeroCuenta`, `titular`, `moneda`, `saldo`, `estadoCuenta` }. `movimientos`: arreglo de { `numeroMovimiento`, `fecha`, `tipoMovimiento`, `accion` (`INGRESO`/`SALIDA`), `importe`, `cuentaReferencia` } |
| `POST Movimiento/registrarDeposito` | `token`, `cuenta`, `importe` | `numeroMovimiento`, `nuevoSaldo` |
| `POST Movimiento/registrarRetiro` | `token`, `cuenta`, `importe`, `clave` | `numeroMovimiento`, `nuevoSaldo` |
| `POST Movimiento/registrarTransferencia` | `token`, `cuentaOrigen`, `cuentaDestino`, `importe`, `clave` | `numeroMovimiento`, `nuevoSaldo` (de la cuenta de origen) |

Notas para el servidor:

- `importe` llega como número JSON (`120.5`); conviene recibirlo como `BigDecimal`/`decimal`. `saldo`, `importe` y `nuevoSaldo` pueden responderse como número o como texto.
- Cuando opera el cliente, `cuenta`/`cuentaOrigen` es la cuenta de su sesión y `clave` llega vacía (ECUD3 paso 6). En un depósito no se envía `clave`.
- El estado de la cuenta se llama `estadoCuenta`, no `estado`, para no confundirlo con el estado de la respuesta.
- `fecha` puede enviarse como ISO 8601 (`2026-10-31T16:40:00`) o ya formateada (`31/10/2026 16:40`).
- Si el token no es válido, el `mensaje` debe contener la palabra "Token" (ECUD4: "Token inválido o sesión expirada"). Así el cliente lo reconoce, borra la sesión y vuelve al inicio de sesión.
- Para un error de negocio, el cliente muestra el `mensaje` tal como llega ("Saldo insuficiente", "Clave de cuenta incorrecta", etc.). Si el mensaje contiene "clave", el cliente borra el campo de clave.

## Ejemplo de respuesta de `Movimiento/consultarMovimientos`

```json
{
  "estado": "OK",
  "mensaje": "Consulta de movimientos exitosa",
  "cuenta": {
    "numeroCuenta": "00100001",
    "titular": "Ana Pérez",
    "moneda": "USD",
    "saldo": 379.50,
    "estadoCuenta": "ACTIVO"
  },
  "movimientos": [
    {
      "numeroMovimiento": 1,
      "fecha": "2026-10-30T09:15:00",
      "tipoMovimiento": "Depósito",
      "accion": "INGRESO",
      "importe": 500.00,
      "cuentaReferencia": null
    }
  ]
}
```

Las pruebas de `src/main/java/ec/edu/monster/pruebas/repositorios` usan estas mismas respuestas y comprueban la ruta y el cuerpo JSON que envía el cliente.

<!-- revisado y aprobado por Marcos Escobar -->
## Operaciones del mashup (Fase 2)

Agencias (ECUD7), conversión de moneda (ECUD10 y ECUD11), transferencia con conversión (ECUD3, alterno 11) y pagos con QR. Las cuatro implementaciones del servidor (TG.1.1 a TG.1.4) publican los mismos nombres de operación, parámetros, campos y mensajes.

- Recursos nuevos: `Agencia`, `Conversion` y `PagoQr`; `registrarTransferenciaConversion` está en `Movimiento`.
- `Agencia/listarAgenciasActivas` y `Conversion/listarMonedas` no piden token y aceptan también `GET`.
- Un token inválido responde 401 y un error de negocio 400, siempre con `estado` y `mensaje` en el cuerpo.

| Operación | Cuerpo | Campos de respuesta si `estado = OK` |
|---|---|---|
| `POST Agencia/listarAgenciasActivas` | — (sin token) | `agencias`: lista de { `codigo`, `nombre`, `direccion`, `ciudad`, `provincia`, `telefono`, `correo`, `horario`, `servicios`, `latitud`, `longitud` }. Solo agencias `ACTIVA` con coordenadas válidas |
| `POST Conversion/listarMonedas` | — (sin token) | `monedas`: lista de { `codigo`, `nombre` }: `EUR`, `GBP`, `JPY`, `CAD`, `MXN`, `BRL`, `CHF`, `CNY` |
| `POST Conversion/convertirMonto` | `token`, `cuenta`, `importe`, `monedaDestino` | `importe`, `monedaOrigen` (`USD`), `monedaDestino`, `tasa`, `importeConvertido`, `fechaTasa` (`AAAA-MM-DD`), `saldoRestante`, `proveedor` (`Frankfurter`). Solo calcula, no registra nada |
| `POST Movimiento/registrarTransferenciaConversion` | `token`, `cuentaOrigen`, `cuentaDestino`, `importe`, `clave`, `monedaDestino` | `numeroMovimiento`, `nuevoSaldo`, `monedaDestino`, `tasa`, `importeConvertido`, `fechaTasa` |
| `POST PagoQr/consultarQr` | `token`, `contenidoQr` | `comercio`: { `nombre`, `ruc`, `direccion`, `contenidoQr` } |
| `POST PagoQr/pagarQr` | `token`, `contenidoQr`, `importe`, `claveIdempotencia` | `pago`: { `referencia`, `fecha`, `comercio`, `ruc`, `cuentaOrigen`, `importe`, `moneda`, `estadoPago`, `numeroMovimiento`, `nuevoSaldo` } |
| `POST PagoQr/consultarPago` | `token`, `referencia` | `pago` (los mismos campos) |
| `POST PagoQr/historialPagos` | `token`, `cuenta` | `pagos`: lista de `pago`, del más reciente al más antiguo (máximo 100) |

Notas:

- La tasa la obtiene el servidor de Frankfurter (`GET https://api.frankfurter.dev/v2/rate/USD/<moneda>`, 5 s, caché de 60 minutos). Nunca se usa una tasa vencida: sin tasa responde «No fue posible obtener el tipo de cambio, intente más tarde». Una moneda fuera de la lista da «Moneda no admitida» y un importe mayor que el saldo, «El importe supera el saldo disponible».
- `convertirMonto` y `registrarTransferenciaConversion` siguen las reglas de perfil de siempre: el cliente solo usa la cuenta de su sesión. En la transferencia, el cliente no envía `clave` y el empleado envía la clave de la cuenta de origen. La transferencia con conversión mueve dólares; la moneda y el equivalente quedan como información en `CONVERSIONES`.
- En `consultarMovimientos`, una transferencia con conversión trae además `monedaDestino`, `importeConvertido`, `tasa` y `fechaTasa` (ECUD2, alterno 7). Un pago con QR llega con `tipoMovimiento` «Pago QR» y su anulación con «Anulación pago QR»; en los dos, `cuentaReferencia` es el nombre del establecimiento.
- El contenido del QR es `EUREKABANK|PAY|<UUID>`. `pagarQr` es solo para el cliente y paga desde la cuenta de su sesión. `claveIdempotencia` es obligatoria (máximo 64 caracteres): repetir la misma clave devuelve el mismo pago con el mensaje «El pago ya fue registrado anteriormente», sin debitar otra vez.
- Mensajes de éxito: «Consulta de agencias exitosa», «Consulta de monedas exitosa», «Conversión realizada correctamente», «Transferencia registrada correctamente», «Código QR válido», «Pago realizado correctamente», «Consulta de pago exitosa», «Consulta de pagos exitosa». Errores del QR: «El código QR no existe», «El código QR no se encuentra activo», «El código QR ha expirado», «El establecimiento no se encuentra activo».
- Solo para el cliente web (perfil empleado), no los usa el móvil: `Agencia` `registrarAgencia`, `listarAgencias`, `cambiarEstadoAgencia` (ECUD9); `PagoQr` `registrarEstablecimiento`, `listarEstablecimientos` (ECUD12) y `anularPago` (ECUD15).

## Servicios externos que usa el móvil (Fase 4)

<!-- revisado y aprobado por Marcos Escobar -->
Los llama el teléfono directamente, nunca el servidor; la ubicación del usuario no sale del teléfono hacia EurekaBank.

- Teselas del mapa: `https://tile.openstreetmap.org/{z}/{x}/{y}.png` (osmdroid en Android, Mapsui en MAUI) con el User-Agent `EurekaBank-Movil/1.0 (ESPE NRC36883)` y la atribución «© OpenStreetMap contributors».
- Rutas (ECUD8): `GET https://router.project-osrm.org/route/v1/driving/{lonOrigen},{latOrigen};{lonAgencia},{latAgencia}?alternatives=3&overview=full&steps=true&geometries=geojson`, 10 s, hasta 3 rutas; sin ruta → «No se encontró una ruta hacia la agencia», cualquier otro fallo → «No fue posible calcular la ruta, intente más tarde».
- La tasa de cambio nunca se pide desde el móvil: la calcula el servidor (`convertirMonto`, `registrarTransferenciaConversion`).
