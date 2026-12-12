package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.modelos.dto.MovimientoResultado;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Client-side access to the RESTful movement routes.
 * Every operation needs the token returned by LoginService.login.
 */
public class MovimientoService {
  private static final Duration ESPERA_RESPUESTA = Duration.ofSeconds(15);
  // The request may have been committed on the server, so retrying blindly could duplicate it
  private static final String SIN_RESPUESTA_A_TIEMPO = "El servidor no respondió a tiempo. "
      + "La operación pudo haberse registrado: verifique el saldo antes de volver a intentarlo";
  private static final String SIN_NUMERO = "El servidor no devolvió el número de movimiento";

  private final String baseUrl;
  private final ClienteRest cliente;

  public MovimientoService() {
    this(WsConfig.getBaseUrl(), ESPERA_RESPUESTA);
  }

  MovimientoService(String baseUrl, Duration esperaRespuesta) {
    this.baseUrl = baseUrl;
    this.cliente = new ClienteRest(esperaRespuesta, SIN_RESPUESTA_A_TIEMPO);
  }

  /** The server takes the employee from the token, so a deposit needs no account key. */
  public MovimientoResultado deposito(String token, String cuenta, BigDecimal importe) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta)
        .put("importe", importe);
    return call(RutasApi.REGISTRAR_DEPOSITO, cuerpo);
  }

  public MovimientoResultado retiro(String token, String cuenta, BigDecimal importe, String clave) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta)
        .put("importe", importe)
        .put("clave", clave);
    return call(RutasApi.REGISTRAR_RETIRO, cuerpo);
  }

  public MovimientoResultado transferencia(
      String token, String cuentaOrigen, String cuentaDestino, BigDecimal importe, String clave) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuentaOrigen", cuentaOrigen)
        .put("cuentaDestino", cuentaDestino)
        .put("importe", importe)
        .put("clave", clave);
    return call(RutasApi.REGISTRAR_TRANSFERENCIA, cuerpo);
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Transfer whose destination receives the equivalent in monedaDestino (ECUD3, alternative flow
   * 11): the server moves dollars and stores the conversion with its rate.
   */
  public MovimientoResultado transferenciaConversion(String token, String cuentaOrigen,
      String cuentaDestino, BigDecimal importe, String clave, String monedaDestino) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuentaOrigen", cuentaOrigen)
        .put("cuentaDestino", cuentaDestino)
        .put("importe", importe)
        .put("clave", clave)
        .put("monedaDestino", monedaDestino);
    return call(RutasApi.REGISTRAR_TRANSFERENCIA_CONVERSION, cuerpo);
  }

  public HistorialCuenta consultarMovimientos(String token, String cuenta) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta);
    ClienteRest.Respuesta respuesta = cliente.post(baseUrl + "/" + RutasApi.CONSULTAR_MOVIMIENTOS, cuerpo);
    if (!respuesta.ok()) {
      return HistorialCuenta.fallo(respuesta.estado(), respuesta.mensaje());
    }
    JSONObject json = respuesta.json();
    return new HistorialCuenta(
        EstadosEnum.OK,
        respuesta.mensaje(),
        cuenta(json.optJSONObject("cuenta")),
        movimientos(json.optJSONArray("movimientos")));
  }

  private static HistorialCuenta.CuentaConsultada cuenta(JSONObject datos) {
    if (datos == null) {
      return new HistorialCuenta.CuentaConsultada("", "", "", null, "");
    }
    return new HistorialCuenta.CuentaConsultada(
        datos.optString("numeroCuenta", ""),
        datos.optString("titular", ""),
        datos.optString("moneda", ""),
        datos.optBigDecimal("saldo", null),
        datos.optString("estadoCuenta", ""));
  }

  /** Personal data of the account holder and the account itself, formatted for the view. */
  public DatosCliente consultarCliente(String token, String cuenta) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta);
    ClienteRest.Respuesta respuesta = cliente.post(baseUrl + "/" + RutasApi.CONSULTAR_CLIENTE, cuerpo);
    if (!respuesta.ok()) {
      return DatosCliente.error(respuesta.estado(), respuesta.mensaje());
    }
    JSONObject json = respuesta.json();
    return new DatosCliente(
        EstadosEnum.OK,
        respuesta.mensaje(),
        cliente(json.optJSONObject("cliente")),
        cuenta(json.optJSONObject("cuenta")));
  }

  private static DatosCliente.ClienteConsultado cliente(JSONObject datos) {
    if (datos == null) {
      return new DatosCliente.ClienteConsultado("", "", "", "", "");
    }
    return new DatosCliente.ClienteConsultado(
        datos.optString("nombre", ""),
        datos.optString("apellido", ""),
        datos.optString("dni", ""),
        datos.optString("direccion", ""),
        datos.optString("estadoCliente", ""));
  }

  private static List<HistorialCuenta.MovimientoConsultado> movimientos(JSONArray datos) {
    List<HistorialCuenta.MovimientoConsultado> filas = new ArrayList<>();
    if (datos == null) {
      return filas;
    }
    for (int i = 0; i < datos.length(); i++) {
      JSONObject mov = datos.optJSONObject(i);
      if (mov == null) {
        continue;
      }
      filas.add(new HistorialCuenta.MovimientoConsultado(
          Formatos.numeroMovimiento(mov.optInt("numeroMovimiento")),
          Formatos.fecha(mov.optString("fecha", "")),
          mov.optString("tipoMovimiento", ""),
          mov.optString("accion", ""),
          mov.optBigDecimal("importe", null),
          Formatos.referencia(mov.optString("cuentaReferencia", "")),
          equivalente(mov)));
    }
    return filas;
  }

  /**
   * Shared logic of the three operations: post the body and read the receipt,
   * so the answer is interpreted once instead of three times.
   */
  private MovimientoResultado call(String ruta, JSONObject cuerpo) {
    ClienteRest.Respuesta respuesta = cliente.post(baseUrl + "/" + ruta, cuerpo);
    if (!respuesta.ok()) {
      return MovimientoResultado.fallo(respuesta.estado(), respuesta.mensaje());
    }
    JSONObject json = respuesta.json();
    // Without a movement number there is no receipt to show, even if estado says OK
    Object numero = json.opt("numeroMovimiento");
    if (!(numero instanceof Number) || ((Number) numero).intValue() <= 0) {
      return MovimientoResultado.error(SIN_NUMERO);
    }
    return new MovimientoResultado(EstadosEnum.OK, respuesta.mensaje(),
        ((Number) numero).intValue(), json.optBigDecimal("nuevoSaldo", null), equivalente(json));
  }

  // revisado y aprobado por Marcos Escobar
  // Conversion data of a transfer (answer or movement row); "" when it has none
  private static String equivalente(JSONObject json) {
    return Formatos.equivalente(json.optBigDecimal("importeConvertido", null),
        json.optString("monedaDestino", ""), json.optBigDecimal("tasa", null),
        json.optString("fechaTasa", ""));
  }
}
