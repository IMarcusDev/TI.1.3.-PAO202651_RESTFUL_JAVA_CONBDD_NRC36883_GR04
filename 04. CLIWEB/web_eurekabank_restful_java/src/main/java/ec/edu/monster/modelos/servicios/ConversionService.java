package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

// revisado y aprobado por Marcos Escobar
/**
 * Client-side access to the RESTful Conversion routes (ECUD10/11). The exchange rate is obtained
 * by the server (Frankfurter, 60-minute cache, never an expired rate): the web client never calls
 * the rates API. listarMonedas is public (empty body, no token); convertirMonto needs the session
 * token, and a 401 becomes SESION_EXPIRADA. The service never throws.
 */
public class ConversionService {
  private static final Duration ESPERA_RESPUESTA = Duration.ofSeconds(15);
  // Nothing is stored by these routes, so a late answer can simply be retried
  private static final String SIN_RESPUESTA_A_TIEMPO =
      "El servidor no respondió a tiempo. Intente nuevamente";

  private final String baseUrl;
  private final ClienteRest cliente;

  public ConversionService() {
    this(WsConfig.getBaseUrl(), ESPERA_RESPUESTA);
  }

  // Used by the tests to point at the fake server
  ConversionService(String baseUrl, Duration esperaRespuesta) {
    this.baseUrl = baseUrl;
    this.cliente = new ClienteRest(esperaRespuesta, SIN_RESPUESTA_A_TIEMPO);
  }

  /** Currencies admitted by the server, with their names (no session needed). */
  public ListaMonedas listarMonedas() {
    ClienteRest.Respuesta r = cliente.post(baseUrl + "/" + RutasApi.LISTAR_MONEDAS, new JSONObject());
    if (!r.ok()) {
      return ListaMonedas.error(r.estado(), r.mensaje());
    }
    List<ListaMonedas.Moneda> lista = new ArrayList<>();
    JSONArray datos = r.json().optJSONArray("monedas");
    for (int i = 0; datos != null && i < datos.length(); i++) {
      JSONObject m = datos.optJSONObject(i);
      String codigo = m == null ? "" : m.optString("codigo", "");
      if (!codigo.isBlank()) {
        lista.add(new ListaMonedas.Moneda(codigo, m.optString("nombre", "")));
      }
    }
    return new ListaMonedas(EstadosEnum.OK, r.mensaje(), lista);
  }

  /** Equivalent of importe USD in monedaDestino; informative, nothing is stored. */
  public ResultadoConversion convertirMonto(String token, String cuenta, BigDecimal importe,
      String monedaDestino) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("cuenta", cuenta)
        .put("importe", importe)
        .put("monedaDestino", monedaDestino);
    ClienteRest.Respuesta r = cliente.post(baseUrl + "/" + RutasApi.CONVERTIR_MONTO, cuerpo);
    if (!r.ok()) {
      return ResultadoConversion.error(r.estado(), r.mensaje());
    }
    JSONObject json = r.json();
    return new ResultadoConversion(EstadosEnum.OK, r.mensaje(), new Conversion(
        json.optBigDecimal("importe", null),
        json.optString("monedaOrigen", "USD"),
        json.optString("monedaDestino", monedaDestino),
        json.optBigDecimal("tasa", null),
        json.optBigDecimal("importeConvertido", null),
        json.optString("fechaTasa", ""),
        json.optBigDecimal("saldoRestante", null),
        json.optString("proveedor", "")));
  }
}
