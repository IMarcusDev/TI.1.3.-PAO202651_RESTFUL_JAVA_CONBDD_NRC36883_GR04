package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.Establecimiento;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
import ec.edu.monster.modelos.dto.ResultadoPago;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Client-side access to the RESTful QR payment routes (api/PagoQr/*).
 * Every operation needs the token returned by LoginService; the server decides what each
 * role may do (Empleado: merchants and reversals, Cliente: payments from their own account).
 * Answers are turned into view models; a 401 becomes SESION_EXPIRADA and a connection
 * failure becomes ERROR, so the services never throw.
 */
public class PagoQrService {
  private static final Duration ESPERA_RESPUESTA = Duration.ofSeconds(15);
  // A payment or a reversal may have been committed on the server
  private static final String SIN_RESPUESTA_A_TIEMPO = "El servidor no respondió a tiempo. "
      + "La operación pudo haberse registrado: verifique el historial de pagos antes de volver a intentarlo";

  private final String baseUrl;
  private final ClienteRest cliente;

  public PagoQrService() {
    this(WsConfig.getBaseUrl(), ESPERA_RESPUESTA);
  }

  PagoQrService(String baseUrl, Duration esperaRespuesta) {
    this.baseUrl = baseUrl;
    this.cliente = new ClienteRest(esperaRespuesta, SIN_RESPUESTA_A_TIEMPO);
  }

  /** Registers a merchant and its QR code (Empleado). */
  public RegistroEstablecimiento registrarEstablecimiento(String token, String nombre, String ruc,
      String direccion, String telefono, String correo, String cuentaReceptora) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("nombre", nombre)
        .put("ruc", ruc)
        .put("direccion", direccion)
        .put("telefono", telefono)
        .put("correo", correo)
        .put("cuentaReceptora", cuentaReceptora);
    ClienteRest.Respuesta r = post(RutasApi.REGISTRAR_ESTABLECIMIENTO, cuerpo);
    if (!r.ok()) {
      return RegistroEstablecimiento.error(r.estado(), r.mensaje());
    }
    return new RegistroEstablecimiento(EstadosEnum.OK, r.mensaje(),
        establecimiento(r.json().optJSONObject("establecimiento")));
  }

  /** Registered merchants with their QR content (Empleado). */
  public ListaEstablecimientos listarEstablecimientos(String token) {
    ClienteRest.Respuesta r = post(RutasApi.LISTAR_ESTABLECIMIENTOS, new JSONObject().put("token", token));
    if (!r.ok()) {
      return ListaEstablecimientos.error(r.estado(), r.mensaje());
    }
    List<Establecimiento> filas = new ArrayList<>();
    JSONArray datos = r.json().optJSONArray("establecimientos");
    for (int i = 0; datos != null && i < datos.length(); i++) {
      Establecimiento e = establecimiento(datos.optJSONObject(i));
      if (e != null) {
        filas.add(e);
      }
    }
    return new ListaEstablecimientos(EstadosEnum.OK, r.mensaje(), filas);
  }

  /** Public data of the merchant behind a QR content (any session). */
  public ConsultaQr consultarQr(String token, String contenidoQr) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("contenidoQr", contenidoQr);
    ClienteRest.Respuesta r = post(RutasApi.CONSULTAR_QR, cuerpo);
    if (!r.ok()) {
      return ConsultaQr.error(r.estado(), r.mensaje());
    }
    JSONObject c = r.json().optJSONObject("comercio");
    if (c == null) {
      return ConsultaQr.error(EstadosEnum.ERROR, "No se pudo consultar el código QR");
    }
    return new ConsultaQr(EstadosEnum.OK, r.mensaje(), new ConsultaQr.Comercio(
        texto(c, "nombre"), texto(c, "ruc"), texto(c, "direccion"), texto(c, "contenidoQr")));
  }

  /**
   * Pays a merchant from the Cliente's session account. The same claveIdempotencia returns the
   * original payment instead of paying twice.
   */
  public ResultadoPago pagarQr(String token, String contenidoQr, BigDecimal importe,
      String claveIdempotencia) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("contenidoQr", contenidoQr)
        .put("importe", importe)
        .put("claveIdempotencia", claveIdempotencia);
    return resultado(post(RutasApi.PAGAR_QR, cuerpo), "No se pudo registrar el pago");
  }

  /** One payment by reference (a Cliente only sees their own). */
  public ResultadoPago consultarPago(String token, String referencia) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("referencia", referencia);
    return resultado(post(RutasApi.CONSULTAR_PAGO, cuerpo), "No se pudo consultar el pago");
  }

  /** Payments of an account, newest first (Cliente: own; Empleado: given account or blank = recent). */
  public HistorialPagos historialPagos(String token, String cuenta) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta);
    ClienteRest.Respuesta r = post(RutasApi.HISTORIAL_PAGOS, cuerpo);
    if (!r.ok()) {
      return HistorialPagos.error(r.estado(), r.mensaje());
    }
    List<Pago> filas = new ArrayList<>();
    JSONArray datos = r.json().optJSONArray("pagos");
    for (int i = 0; datos != null && i < datos.length(); i++) {
      JSONObject p = datos.optJSONObject(i);
      if (p != null) {
        filas.add(pago(p));
      }
    }
    return new HistorialPagos(EstadosEnum.OK, r.mensaje(), filas);
  }

  /** Reverses a PAGADO payment (Empleado); the reason is stored for the audit. */
  public ResultadoPago anularPago(String token, String referencia, String motivo) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("referencia", referencia)
        .put("motivo", motivo);
    return resultado(post(RutasApi.ANULAR_PAGO, cuerpo), "No se pudo anular el pago");
  }

  private ClienteRest.Respuesta post(String ruta, JSONObject cuerpo) {
    return cliente.post(baseUrl + "/" + ruta, cuerpo);
  }

  // Without the receipt there is nothing to show, even if estado says OK
  private static ResultadoPago resultado(ClienteRest.Respuesta r, String sinPago) {
    if (!r.ok()) {
      return ResultadoPago.error(r.estado(), r.mensaje());
    }
    JSONObject p = r.json().optJSONObject("pago");
    if (p == null) {
      return ResultadoPago.error(EstadosEnum.ERROR, sinPago);
    }
    return new ResultadoPago(EstadosEnum.OK, r.mensaje(), pago(p));
  }

  // JSON -> view models (dates and movement number already formatted)

  private static Establecimiento establecimiento(JSONObject e) {
    if (e == null) {
      return null;
    }
    return new Establecimiento(e.optInt("idEstablecimiento"), texto(e, "nombre"), texto(e, "ruc"),
        texto(e, "direccion"), texto(e, "telefono"), texto(e, "correo"), texto(e, "cuentaReceptora"),
        texto(e, "estadoEstablecimiento"), texto(e, "empleadoRegistro"),
        Formatos.fecha(texto(e, "fechaRegistro")), texto(e, "contenidoQr"));
  }

  private static Pago pago(JSONObject p) {
    return new Pago(texto(p, "referencia"), Formatos.fecha(texto(p, "fecha")), texto(p, "comercio"),
        texto(p, "ruc"), texto(p, "cuentaOrigen"), p.optBigDecimal("importe", null), texto(p, "moneda"),
        texto(p, "estadoPago"), Formatos.numeroMovimiento(p.optInt("numeroMovimiento")),
        p.optBigDecimal("nuevoSaldo", null), texto(p, "anuladoPor"), texto(p, "motivoAnulacion"),
        Formatos.fecha(texto(p, "fechaAnulacion")));
  }

  // A missing or null field is an empty text, never the word "null"
  private static String texto(JSONObject json, String campo) {
    return json.isNull(campo) ? "" : json.optString(campo, "");
  }
}
