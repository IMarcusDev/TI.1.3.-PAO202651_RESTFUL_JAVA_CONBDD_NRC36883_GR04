package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Cotizacion;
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
   * Quote of a transfer (ECUD3, alternative flow 11): the server validates it like the transfer
   * (without the key) and, between accounts of different currencies, answers the rate, its date
   * and the amount the destination will receive. Nothing is stored.
   */
  public Cotizacion cotizarTransferencia(String token, String cuentaOrigen, String cuentaDestino,
      BigDecimal importe) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuentaOrigen", cuentaOrigen)
        .put("cuentaDestino", cuentaDestino)
        .put("importe", importe);
    ClienteRest.Respuesta respuesta = cliente.post(baseUrl + "/" + RutasApi.COTIZAR_TRANSFERENCIA, cuerpo);
    if (!respuesta.ok()) {
      return Cotizacion.error(respuesta.estado(), respuesta.mensaje());
    }
    JSONObject json = respuesta.json();
    return new Cotizacion(EstadosEnum.OK, respuesta.mensaje(), json.optBoolean("conversion", false),
        json.optBigDecimal("importe", null), json.optString("monedaOrigen", ""),
        json.optString("monedaDestino", ""), json.optBigDecimal("tasa", null),
        json.optString("fechaTasa", ""), json.optBigDecimal("importeConvertido", null));
  }

  // revisado y aprobado por Marcos Escobar
  /**
   * Currency of an account (USD, EUR, JPY or RUB) taken from consultarMovimientos, or null when
   * it cannot be read (unknown account, no connection, expired session...): the caller then shows
   * no code and the server validates as always.
   */
  public String monedaDeCuenta(String token, String cuenta) {
    HistorialCuenta historial = consultarMovimientos(token, cuenta);
    if (historial.estado() != EstadosEnum.OK || historial.getCuenta() == null) {
      return null;
    }
    String moneda = Formatos.codigo(historial.getCuenta().getMoneda());
    return moneda.isEmpty() ? null : moneda;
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
    HistorialCuenta.CuentaConsultada datosCuenta = cuenta(json.optJSONObject("cuenta"));
    // revisado y aprobado por Marcos Escobar: every amount is in the currency of the account
    return new HistorialCuenta(
        EstadosEnum.OK,
        respuesta.mensaje(),
        datosCuenta,
        movimientos(json.optJSONArray("movimientos"), Formatos.codigo(datosCuenta.moneda())));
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

  // revisado y aprobado por Marcos Escobar: moneda is the currency of the queried account
  private static List<HistorialCuenta.MovimientoConsultado> movimientos(JSONArray datos,
      String moneda) {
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
          // revisado y aprobado por Marcos Escobar: counterpart of a transfer between currencies;
          // importe is already in the currency of the queried account
          Formatos.contraparte(mov.optBigDecimal("importeOrigen", null),
              mov.optString("monedaOrigen", ""), mov.optBigDecimal("importeConvertido", null),
              mov.optString("monedaDestino", ""), mov.optBigDecimal("tasa", null),
              mov.optString("fechaTasa", "")),
          moneda));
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
    // revisado y aprobado por Marcos Escobar: a transfer between currencies also answers the
    // credited amount, the rate and its date the server applied
    if (!json.optBoolean("conversion", false) || json.optBigDecimal("importeConvertido", null) == null) {
      return new MovimientoResultado(EstadosEnum.OK, respuesta.mensaje(),
          ((Number) numero).intValue(), json.optBigDecimal("nuevoSaldo", null));
    }
    return new MovimientoResultado(EstadosEnum.OK, respuesta.mensaje(),
        ((Number) numero).intValue(), json.optBigDecimal("nuevoSaldo", null),
        Formatos.codigo(json.optString("monedaOrigen", "")),
        Formatos.dinero(json.optBigDecimal("importeConvertido", null),
            json.optString("monedaDestino", "")),
        Formatos.tasa(json.optBigDecimal("tasa", null)) + " al "
            + Formatos.dia(json.optString("fechaTasa", "")));
  }
}
