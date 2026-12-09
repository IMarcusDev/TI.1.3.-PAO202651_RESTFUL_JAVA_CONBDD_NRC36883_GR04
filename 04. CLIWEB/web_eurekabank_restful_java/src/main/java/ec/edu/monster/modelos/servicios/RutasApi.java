package ec.edu.monster.modelos.servicios;

/**
 * REST routes the client consumes, relative to the configured base URL
 * (http://{ws.host}:{ws.port}/{ws.context}).
 *
 * <p>Mirrors the RESTful server ({@code LoginWebService}, {@code MovimientoWebService},
 * {@code ClienteWebService} and {@code PagoQrWebService}).
 * JAX-RS paths are case-sensitive, so "Login", "Movimiento" and "PagoQr" must keep their capitals.
 * All routes are POST with a JSON body; the session token travels in the body, and an unknown or
 * expired token answers HTTP 401. If the server changes, adjust the routes here and the JSON field
 * names in {@link LoginService}, {@link MovimientoService} and {@link PagoQrService}; nothing else
 * depends on them.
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

  private RutasApi() {
    // Constants only
  }
}
