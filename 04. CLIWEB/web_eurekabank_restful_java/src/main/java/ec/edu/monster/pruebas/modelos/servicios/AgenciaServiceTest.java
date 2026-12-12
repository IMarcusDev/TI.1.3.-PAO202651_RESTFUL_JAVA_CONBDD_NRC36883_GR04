package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.fakes.FakeRestServer;
import ec.edu.monster.modelos.dto.Agencia;
import ec.edu.monster.modelos.dto.AgenciaPublica;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.ListaAgencias;
import ec.edu.monster.modelos.dto.ListaAgenciasPublicas;
import ec.edu.monster.modelos.dto.ResultadoAgencia;
import java.math.BigDecimal;
import java.time.Duration;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Calls the real AgenciaService against a fake RESTful server: every route, the JSON body it
 * sends (token inside the body, none for the public list) and how each answer becomes a view
 * model (dates as dd/MM/yyyy HH:mm, coordinates kept as BigDecimal).
 */
class AgenciaServiceTest {
  private static final String EXPIRADA = "Su sesión expiró o no es válida. Inicie sesión nuevamente.";
  private static final String TOKEN_INVALIDO = "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido\"}";

  private static final String PUBLICA = "{\"codigo\":\"AGE001\",\"nombre\":\"Agencia Centro\","
      + "\"direccion\":\"Av. Amazonas N24-03\",\"ciudad\":\"Quito\",\"provincia\":\"Pichincha\","
      + "\"telefono\":\"022456789\",\"correo\":\"centro@eurekabank.ec\","
      + "\"horario\":\"Lunes a viernes 08:30-17:00\",\"servicios\":\"Depósitos, retiros, transferencias\","
      + "\"latitud\":-0.2201640,\"longitud\":-78.5123270}";

  private static final String AGENCIA = "{\"idAgencia\":6,\"codigo\":\"AGE006\",\"nombre\":\"Agencia Valle\","
      + "\"direccion\":\"Av. Ilaló 1234\",\"ciudad\":\"Sangolquí\",\"provincia\":\"Pichincha\","
      + "\"telefono\":\"022111222\",\"correo\":\"valle@eurekabank.ec\",\"latitud\":-0.2920000,"
      + "\"longitud\":-78.4590000,\"horario\":\"Lunes a sábado 09:00-14:00\",\"servicios\":\"Depósitos\","
      + "\"estadoAgencia\":\"ACTIVA\",\"empleadoRegistro\":\"cajero\",\"fechaRegistro\":\"2026-12-08T10:15:00\"}";

  private FakeRestServer server;
  private AgenciaService service;

  @BeforeEach
  void setUp() throws Exception {
    server = FakeRestServer.start();
    service = new AgenciaService(server.baseUrl(), Duration.ofMillis(500));
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private void assertRoute(String ruta) {
    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Agencia/" + ruta, server.lastPath());
  }

  // ===== listarAgenciasActivas (public) =====

  @Test
  void listarAgenciasActivasSendsAnEmptyBodyAndMapsThePublicData() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de agencias exitosa\",\"agencias\":["
        + PUBLICA + ",{\"codigo\":\"AGE002\",\"nombre\":\"Agencia Norte\",\"telefono\":null,"
        + "\"latitud\":-0.15182,\"longitud\":-78.48412}]}");

    ListaAgenciasPublicas l = service.listarAgenciasActivas();

    assertRoute("listarAgenciasActivas");
    // Public operation: no token travels
    assertTrue(server.lastBody().isEmpty());
    assertEquals(EstadosEnum.OK, l.estado());
    assertEquals("Consulta de agencias exitosa", l.mensaje());
    assertEquals(2, l.agencias().size());
    AgenciaPublica a = l.agencias().get(0);
    assertEquals("AGE001", a.codigo());
    assertEquals("Agencia Centro", a.nombre());
    assertEquals("Av. Amazonas N24-03", a.direccion());
    assertEquals("Quito", a.ciudad());
    assertEquals("Pichincha", a.provincia());
    assertEquals("022456789", a.telefono());
    assertEquals("centro@eurekabank.ec", a.correo());
    assertEquals("Lunes a viernes 08:30-17:00", a.horario());
    assertEquals("Depósitos, retiros, transferencias", a.servicios());
    assertEquals(new BigDecimal("-0.2201640"), a.latitud());
    assertEquals(new BigDecimal("-78.5123270"), a.longitud());
    AgenciaPublica norte = l.agencias().get(1);
    assertEquals("AGE002", norte.codigo());
    // Missing optional text stays null so /api/agencias writes JSON null
    assertNull(norte.telefono());
    assertNull(norte.direccion());
  }

  @Test
  void listarAgenciasActivasWithoutCoordinatesKeepsThemNull() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"ok\",\"agencias\":[{\"codigo\":\"AGE004\","
        + "\"latitud\":null}]}");

    AgenciaPublica a = service.listarAgenciasActivas().agencias().get(0);

    assertNull(a.latitud());
    assertNull(a.longitud());
    assertFalse(a.tieneCoordenadasValidas());
  }

  @Test
  void listarAgenciasActivasServerErrorIsReturnedAsIs() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Servicio no disponible\"}");

    ListaAgenciasPublicas l = service.listarAgenciasActivas();

    assertEquals(EstadosEnum.ERROR, l.estado());
    assertEquals("Servicio no disponible", l.mensaje());
    assertTrue(l.agencias().isEmpty());
  }

  // ===== registrarAgencia =====

  @Test
  void registrarAgenciaSendsEveryFieldAndMapsTheAgency() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Agencia registrada correctamente\","
        + "\"agencia\":" + AGENCIA + "}");

    ResultadoAgencia r = service.registrarAgencia("t1", "AGE006", "Agencia Valle", "Av. Ilaló 1234",
        "Sangolquí", "Pichincha", "022111222", "valle@eurekabank.ec", new BigDecimal("-0.2920000"),
        new BigDecimal("-78.4590000"), "Lunes a sábado 09:00-14:00", "Depósitos");

    assertRoute("registrarAgencia");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("AGE006", body.getString("codigo"));
    assertEquals("Agencia Valle", body.getString("nombre"));
    assertEquals("Av. Ilaló 1234", body.getString("direccion"));
    assertEquals("Sangolquí", body.getString("ciudad"));
    assertEquals("Pichincha", body.getString("provincia"));
    assertEquals("022111222", body.getString("telefono"));
    assertEquals("valle@eurekabank.ec", body.getString("correo"));
    // Coordinates travel as JSON numbers, never as text (org.json drops the trailing zeros)
    assertTrue(body.get("latitud") instanceof Number, body.toString());
    assertEquals(0, new BigDecimal("-0.292").compareTo(body.getBigDecimal("latitud")), body.toString());
    assertEquals(0, new BigDecimal("-78.459").compareTo(body.getBigDecimal("longitud")), body.toString());
    assertEquals("Lunes a sábado 09:00-14:00", body.getString("horario"));
    assertEquals("Depósitos", body.getString("servicios"));

    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("Agencia registrada correctamente", r.mensaje());
    Agencia a = r.getAgencia();
    assertEquals(6, a.getId());
    assertEquals("AGE006", a.getCodigo());
    assertEquals("Agencia Valle", a.getNombre());
    assertEquals("Av. Ilaló 1234", a.getDireccion());
    assertEquals("Sangolquí", a.getCiudad());
    assertEquals("Pichincha", a.getProvincia());
    assertEquals("022111222", a.getTelefono());
    assertEquals("valle@eurekabank.ec", a.getCorreo());
    assertEquals(new BigDecimal("-0.2920000"), a.getLatitud());
    assertEquals(new BigDecimal("-78.4590000"), a.getLongitud());
    assertEquals("Lunes a sábado 09:00-14:00", a.getHorario());
    assertEquals("Depósitos", a.getServicios());
    assertEquals("ACTIVA", a.getEstado());
    assertTrue(a.isActiva());
    assertEquals("cajero", a.getEmpleadoRegistro());
    assertEquals("08/12/2026 10:15", a.getFechaRegistro());
  }

  @Test
  void registrarAgenciaServerErrorIsReturnedAsIs() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"El código de agencia ya existe\"}");

    ResultadoAgencia r = service.registrarAgencia("t1", "AGE001", "Otra", "Dir", "Quito", "Pichincha",
        "", "", BigDecimal.ONE, BigDecimal.ONE, "", "");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("El código de agencia ya existe", r.mensaje());
    assertNull(r.getAgencia());
  }

  @Test
  void registrarAgencia401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    ResultadoAgencia r = service.registrarAgencia("t1", "AGE006", "n", "d", "c", "p", "", "",
        BigDecimal.ONE, BigDecimal.ONE, "", "");

    assertEquals(EstadosEnum.SESION_EXPIRADA, r.estado());
    assertEquals(EXPIRADA, r.mensaje());
    assertNull(r.getAgencia());
  }

  @Test
  void registrarAgenciaOkWithoutAgencyIsAnError() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Agencia registrada correctamente\"}");

    ResultadoAgencia r = service.registrarAgencia("t1", "AGE006", "n", "d", "c", "p", "", "",
        BigDecimal.ONE, BigDecimal.ONE, "", "");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("No se pudo registrar la agencia", r.mensaje());
    assertNull(r.getAgencia());
  }

  // ===== listarAgencias =====

  @Test
  void listarAgenciasSendsTheTokenAndMapsBothStates() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de agencias exitosa\",\"agencias\":["
        + AGENCIA + ",{\"idAgencia\":9,\"codigo\":\"AGE009\",\"estadoAgencia\":\"INACTIVA\","
        + "\"telefono\":null,\"fechaRegistro\":\"2026-12-01T08:00:00\"}]}");

    ListaAgencias l = service.listarAgencias("t1");

    assertRoute("listarAgencias");
    assertEquals("t1", server.lastBody().getString("token"));
    assertEquals(EstadosEnum.OK, l.estado());
    assertEquals("Consulta de agencias exitosa", l.mensaje());
    assertFalse(l.isSinAgencias());
    assertEquals(2, l.getAgencias().size());
    Agencia activa = l.getAgencias().get(0);
    assertEquals("AGE006", activa.getCodigo());
    assertTrue(activa.isActiva());
    Agencia inactiva = l.getAgencias().get(1);
    assertEquals(9, inactiva.getId());
    assertEquals("AGE009", inactiva.getCodigo());
    assertEquals("INACTIVA", inactiva.getEstado());
    assertFalse(inactiva.isActiva());
    // A JSON null is an empty text, never the word "null"
    assertEquals("", inactiva.getTelefono());
    assertEquals("01/12/2026 08:00", inactiva.getFechaRegistro());
  }

  @Test
  void listarAgenciasByAClienteReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Operación no permitida para su perfil\"}");

    ListaAgencias l = service.listarAgencias("t-cliente");

    assertEquals(EstadosEnum.ERROR, l.estado());
    assertEquals("Operación no permitida para su perfil", l.mensaje());
    assertTrue(l.isSinAgencias());
  }

  @Test
  void listarAgencias401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    ListaAgencias l = service.listarAgencias("t1");

    assertEquals(EstadosEnum.SESION_EXPIRADA, l.estado());
    assertEquals(EXPIRADA, l.mensaje());
    assertTrue(l.isSinAgencias());
  }

  // ===== cambiarEstadoAgencia =====

  @Test
  void cambiarEstadoAgenciaSendsCodeAndStateAndMapsTheAgency() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Estado de la agencia actualizado correctamente\","
        + "\"agencia\":" + AGENCIA.replace("ACTIVA", "INACTIVA") + "}");

    ResultadoAgencia r = service.cambiarEstadoAgencia("t1", "AGE006", "INACTIVA");

    assertRoute("cambiarEstadoAgencia");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("AGE006", body.getString("codigo"));
    assertEquals("INACTIVA", body.getString("estado"));
    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("Estado de la agencia actualizado correctamente", r.mensaje());
    assertEquals("AGE006", r.getAgencia().getCodigo());
    assertFalse(r.getAgencia().isActiva());
  }

  @Test
  void cambiarEstadoAgenciaOfAnUnknownCodeReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"La agencia no existe\"}");

    ResultadoAgencia r = service.cambiarEstadoAgencia("t1", "AGE777", "INACTIVA");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("La agencia no existe", r.mensaje());
    assertNull(r.getAgencia());
  }

  @Test
  void cambiarEstadoAgencia401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    ResultadoAgencia r = service.cambiarEstadoAgencia("t1", "AGE001", "INACTIVA");

    assertEquals(EstadosEnum.SESION_EXPIRADA, r.estado());
    assertEquals(EXPIRADA, r.mensaje());
    assertNull(r.getAgencia());
  }

  /** Nothing is listening: every operation answers estado ERROR with the connection message. */
  @Test
  void serverDownReturnsConnectionErrorForEveryOperation() throws Exception {
    String base = FakeRestServer.unreachableBaseUrl();
    AgenciaService caido = new AgenciaService(base, Duration.ofMillis(500));
    String prefijo = "No se pudo conectar con el servidor: " + base + "/api/Agencia/";

    ListaAgenciasPublicas publicas = caido.listarAgenciasActivas();
    assertEquals(EstadosEnum.ERROR, publicas.estado());
    assertEquals(prefijo + "listarAgenciasActivas", publicas.mensaje());
    assertTrue(publicas.agencias().isEmpty());

    ListaAgencias lista = caido.listarAgencias("t1");
    assertEquals(EstadosEnum.ERROR, lista.estado());
    assertEquals(prefijo + "listarAgencias", lista.mensaje());
    assertTrue(lista.isSinAgencias());

    ResultadoAgencia registro = caido.registrarAgencia("t1", "AGE006", "n", "d", "c", "p", "", "",
        BigDecimal.ONE, BigDecimal.ONE, "", "");
    assertEquals(EstadosEnum.ERROR, registro.estado());
    assertEquals(prefijo + "registrarAgencia", registro.mensaje());
    assertNull(registro.getAgencia());

    ResultadoAgencia estado = caido.cambiarEstadoAgencia("t1", "AGE001", "INACTIVA");
    assertEquals(EstadosEnum.ERROR, estado.estado());
    assertEquals(prefijo + "cambiarEstadoAgencia", estado.mensaje());
    assertNull(estado.getAgencia());
  }
}
