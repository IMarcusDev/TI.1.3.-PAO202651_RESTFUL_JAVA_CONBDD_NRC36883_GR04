package ec.edu.monster.modelos.servicios;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.Formatos;
import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Client-side access to the RESTful agency routes (api/Agencia/*), used by the routes map.
 * listarAgenciasActivas is public (empty body, no token); the other operations need the token
 * of an Empleado, the server decides it. Answers are turned into view models; a 401 becomes
 * SESION_EXPIRADA and a connection failure becomes ERROR, so the service never throws.
 */
public class AgenciaService {
  private static final Duration ESPERA_RESPUESTA = Duration.ofSeconds(15);
  // A registration or a state change may have been committed on the server
  private static final String SIN_RESPUESTA_A_TIEMPO = "El servidor no respondió a tiempo. "
      + "La operación pudo haberse registrado: actualice la lista de agencias antes de volver a intentarlo";

  private final String baseUrl;
  private final ClienteRest cliente;

  public AgenciaService() {
    this(WsConfig.getBaseUrl(), ESPERA_RESPUESTA);
  }

  AgenciaService(String baseUrl, Duration esperaRespuesta) {
    this.baseUrl = baseUrl;
    this.cliente = new ClienteRest(esperaRespuesta, SIN_RESPUESTA_A_TIEMPO);
  }

  /** ACTIVA agencies with valid coordinates, public data only (no session needed). */
  public ListaAgenciasPublicas listarAgenciasActivas() {
    ClienteRest.Respuesta r = post(RutasApi.LISTAR_AGENCIAS_ACTIVAS, new JSONObject());
    if (!r.ok()) {
      return ListaAgenciasPublicas.error(r.estado(), r.mensaje());
    }
    List<AgenciaPublica> filas = new ArrayList<>();
    JSONArray datos = r.json().optJSONArray("agencias");
    for (int i = 0; datos != null && i < datos.length(); i++) {
      JSONObject a = datos.optJSONObject(i);
      if (a != null) {
        // Missing text stays null: /api/agencias writes it as JSON null
        filas.add(new AgenciaPublica(opcional(a, "codigo"), opcional(a, "nombre"),
            opcional(a, "direccion"), opcional(a, "ciudad"), opcional(a, "provincia"),
            opcional(a, "telefono"), opcional(a, "correo"), opcional(a, "horario"),
            opcional(a, "servicios"), a.optBigDecimal("latitud", null), a.optBigDecimal("longitud", null)));
      }
    }
    return new ListaAgenciasPublicas(EstadosEnum.OK, r.mensaje(), filas);
  }

  /** Registers a new ACTIVA agency (Empleado). */
  public ResultadoAgencia registrarAgencia(String token, String codigo, String nombre, String direccion,
      String ciudad, String provincia, String telefono, String correo, BigDecimal latitud,
      BigDecimal longitud, String horario, String servicios) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("codigo", codigo)
        .put("nombre", nombre)
        .put("direccion", direccion)
        .put("ciudad", ciudad)
        .put("provincia", provincia)
        .put("telefono", telefono)
        .put("correo", correo)
        .put("latitud", latitud)
        .put("longitud", longitud)
        .put("horario", horario)
        .put("servicios", servicios);
    return resultado(post(RutasApi.REGISTRAR_AGENCIA, cuerpo), "No se pudo registrar la agencia");
  }

  /** Every agency, active or not (Empleado). */
  public ListaAgencias listarAgencias(String token) {
    ClienteRest.Respuesta r = post(RutasApi.LISTAR_AGENCIAS, new JSONObject().put("token", token));
    if (!r.ok()) {
      return ListaAgencias.error(r.estado(), r.mensaje());
    }
    List<Agencia> filas = new ArrayList<>();
    JSONArray datos = r.json().optJSONArray("agencias");
    for (int i = 0; datos != null && i < datos.length(); i++) {
      JSONObject a = datos.optJSONObject(i);
      if (a != null) {
        filas.add(agencia(a));
      }
    }
    return new ListaAgencias(EstadosEnum.OK, r.mensaje(), filas);
  }

  /** Activates or deactivates an agency, estado ACTIVA | INACTIVA (Empleado). */
  public ResultadoAgencia cambiarEstadoAgencia(String token, String codigo, String estado) {
    JSONObject cuerpo = new JSONObject()
        .put("token", token)
        .put("codigo", codigo)
        .put("estado", estado);
    return resultado(post(RutasApi.CAMBIAR_ESTADO_AGENCIA, cuerpo),
        "No se pudo cambiar el estado de la agencia");
  }

  private ClienteRest.Respuesta post(String ruta, JSONObject cuerpo) {
    return cliente.post(baseUrl + "/" + ruta, cuerpo);
  }

  // Without the agency there is nothing to show, even if estado says OK
  private static ResultadoAgencia resultado(ClienteRest.Respuesta r, String sinAgencia) {
    if (!r.ok()) {
      return ResultadoAgencia.error(r.estado(), r.mensaje());
    }
    JSONObject a = r.json().optJSONObject("agencia");
    if (a == null) {
      return ResultadoAgencia.error(EstadosEnum.ERROR, sinAgencia);
    }
    return new ResultadoAgencia(EstadosEnum.OK, r.mensaje(), agencia(a));
  }

  // JSON -> view model (registration date already formatted)
  private static Agencia agencia(JSONObject a) {
    return new Agencia(a.optInt("idAgencia"), texto(a, "codigo"), texto(a, "nombre"),
        texto(a, "direccion"), texto(a, "ciudad"), texto(a, "provincia"), texto(a, "telefono"),
        texto(a, "correo"), a.optBigDecimal("latitud", null), a.optBigDecimal("longitud", null),
        texto(a, "horario"), texto(a, "servicios"), texto(a, "estadoAgencia"),
        texto(a, "empleadoRegistro"), Formatos.fecha(texto(a, "fechaRegistro")));
  }

  // A missing or null field is an empty text, never the word "null"
  private static String texto(JSONObject json, String campo) {
    return json.isNull(campo) ? "" : json.optString(campo, "");
  }

  // A missing or null field stays null
  private static String opcional(JSONObject json, String campo) {
    return json.isNull(campo) ? null : json.optString(campo, null);
  }
}
