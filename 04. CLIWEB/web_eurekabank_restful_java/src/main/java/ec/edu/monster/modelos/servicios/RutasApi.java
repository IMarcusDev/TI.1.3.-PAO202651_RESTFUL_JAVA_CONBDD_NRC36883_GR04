package ec.edu.monster.modelos.servicios;

/**
 * REST routes the client consumes, relative to the configured base URL
 * (http://{ws.host}:{ws.port}/{ws.context}).
 *
 * <p>Mirrors the RESTful server ({@code LoginWebService}, {@code MovimientoWebService},
 * {@code ClienteWebService}, {@code PagoQrWebService} and {@code AgenciaWebService}).
 * JAX-RS paths are case-sensitive, so "Login", "Movimiento", "PagoQr" and "Agencia" must keep their
 * capitals. All routes are POST with a JSON body; the session token travels in the body (except the
 * public listarAgenciasActivas), and an unknown or expired token answers HTTP 401. If the server
 * changes, adjust the routes here and the JSON field names in {@link LoginService},
 * {@link MovimientoService}, {@link PagoQrService} and {@link AgenciaService}; nothing else depends
 * on them.
 *
 * <pre>
 * POST api/Login/loginEmpleado   {"usuario","clave"}
 *      -> {"estado","mensaje","token","nombre","tipoUsuario","perfil"}
 * POST api/Login/loginCliente    {"cuenta","clave"}
 *      -> {"estado","mensaje","token","nombre","tipoUsuario","perfil"}
 * POST api/Login/logout          {"token"}
 * POST api/Movimiento/registrarDeposito        {"token","cuenta","importe"}
 * POST api/Movimiento/registrarRetiro          {"token","cuenta","importe","clave"}
 * POST api/Movimiento/registrarTransferencia   {"token","cuentaOrigen","cuentaDestino","importe","clave"}
 *      -> {"estado","mensaje","numeroMovimiento","nuevoSaldo"}
 * POST api/Movimiento/consultarMovimientos     {"token","cuenta"}
 *      -> {"estado","mensaje","cuenta":{...},"movimientos":[{...}]}
 * POST api/Cliente/consultarCliente            {"token","cuenta"}
 *      -> {"estado","mensaje","cliente":{...},"cuenta":{...}}
 * POST api/PagoQr/registrarEstablecimiento {"token","nombre","ruc","direccion","telefono","correo",
 *                                          "cuentaReceptora"} -> {"estado","mensaje","establecimiento":{...}}
 * POST api/PagoQr/listarEstablecimientos   {"token"} -> {"estado","mensaje","establecimientos":[{...}]}
 * POST api/PagoQr/consultarQr              {"token","contenidoQr"} -> {"estado","mensaje","comercio":{...}}
 * POST api/PagoQr/pagarQr                  {"token","contenidoQr","importe","claveIdempotencia"}
 *                                          -> {"estado","mensaje","pago":{...}}
 * POST api/PagoQr/consultarPago            {"token","referencia"} -> {"estado","mensaje","pago":{...}}
 * POST api/PagoQr/historialPagos           {"token","cuenta"} -> {"estado","mensaje","pagos":[{...}]}
 * POST api/PagoQr/anularPago               {"token","referencia","motivo"} -> {"estado","mensaje","pago":{...}}
 * POST api/Agencia/listarAgenciasActivas   {} -> {"estado","mensaje","agencias":[{...}]} (public, no token)
 * POST api/Agencia/registrarAgencia        {"token","codigo","nombre","direccion","ciudad","provincia",
 *                                          "telefono","correo","latitud","longitud","horario","servicios"}
 *                                          -> {"estado","mensaje","agencia":{...}}
 * POST api/Agencia/listarAgencias          {"token"} -> {"estado","mensaje","agencias":[{...}]}
 * POST api/Agencia/cambiarEstadoAgencia    {"token","codigo","estado"} -> {"estado","mensaje","agencia":{...}}
 * (revisado y aprobado por Marcos Escobar: conversion, ECUD10/11 and ECUD3 alternative flow 11)
 * POST api/Conversion/listarMonedas        {} -> {"estado","mensaje","monedas":[{"codigo","nombre"}]}
 *                                          (public, no token)
 * POST api/Conversion/convertirMonto       {"token","cuenta","importe","monedaDestino"}
 *      -> {"estado","mensaje","importe","monedaOrigen","monedaDestino","tasa","importeConvertido",
 *          "fechaTasa","saldoRestante","proveedor"}
 * (revisado y aprobado por Marcos Escobar: multicurrency accounts, Fase 6)
 * POST api/Movimiento/cotizarTransferencia {"token","cuentaOrigen","cuentaDestino","importe"}
 *      -> {"estado","mensaje","conversion","importe","monedaOrigen","monedaDestino","tasa",
 *          "fechaTasa","importeConvertido","proveedor"} (nothing is stored)
 * registrarTransferencia between accounts of different currencies also answers "conversion",
 * "monedaOrigen", "monedaDestino", "tasa", "importeConvertido" and "fechaTasa"; the cuenta of
 * consultarMovimientos carries its "moneda" and the movements may carry "importeOrigen",
 * "monedaOrigen", "importeConvertido", "monedaDestino", "tasa" and "fechaTasa".
 * </pre>
 */
public final class RutasApi {
  public static final String LOGIN_EMPLEADO = "api/Login/loginEmpleado";
  public static final String LOGIN_CLIENTE = "api/Login/loginCliente";
  public static final String LOGOUT = "api/Login/logout";

  public static final String REGISTRAR_DEPOSITO = "api/Movimiento/registrarDeposito";
  public static final String REGISTRAR_RETIRO = "api/Movimiento/registrarRetiro";
  public static final String REGISTRAR_TRANSFERENCIA = "api/Movimiento/registrarTransferencia";
  public static final String CONSULTAR_MOVIMIENTOS = "api/Movimiento/consultarMovimientos";

  public static final String CONSULTAR_CLIENTE = "api/Cliente/consultarCliente";

  public static final String REGISTRAR_ESTABLECIMIENTO = "api/PagoQr/registrarEstablecimiento";
  public static final String LISTAR_ESTABLECIMIENTOS = "api/PagoQr/listarEstablecimientos";
  public static final String CONSULTAR_QR = "api/PagoQr/consultarQr";
  public static final String PAGAR_QR = "api/PagoQr/pagarQr";
  public static final String CONSULTAR_PAGO = "api/PagoQr/consultarPago";
  public static final String HISTORIAL_PAGOS = "api/PagoQr/historialPagos";
  public static final String ANULAR_PAGO = "api/PagoQr/anularPago";

  public static final String LISTAR_AGENCIAS_ACTIVAS = "api/Agencia/listarAgenciasActivas";
  public static final String REGISTRAR_AGENCIA = "api/Agencia/registrarAgencia";
  public static final String LISTAR_AGENCIAS = "api/Agencia/listarAgencias";
  public static final String CAMBIAR_ESTADO_AGENCIA = "api/Agencia/cambiarEstadoAgencia";

  // revisado y aprobado por Marcos Escobar
  public static final String LISTAR_MONEDAS = "api/Conversion/listarMonedas";
  public static final String CONVERTIR_MONTO = "api/Conversion/convertirMonto";
  // revisado y aprobado por Marcos Escobar: multicurrency accounts (Fase 6)
  public static final String COTIZAR_TRANSFERENCIA = "api/Movimiento/cotizarTransferencia";

  private RutasApi() {
    // Constants only
  }
}
