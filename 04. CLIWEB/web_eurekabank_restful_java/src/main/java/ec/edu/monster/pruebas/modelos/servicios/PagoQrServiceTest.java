package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.fakes.FakeRestServer;
import ec.edu.monster.modelos.dto.ConsultaQr;
import ec.edu.monster.modelos.dto.Establecimiento;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.HistorialPagos;
import ec.edu.monster.modelos.dto.ListaEstablecimientos;
import ec.edu.monster.modelos.dto.Pago;
import ec.edu.monster.modelos.dto.RegistroEstablecimiento;
import ec.edu.monster.modelos.dto.ResultadoPago;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Calls the real PagoQrService against a fake RESTful server: every route, the JSON body it
 * sends (token inside the body) and how each answer becomes a view model.
 */
class PagoQrServiceTest {
  private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";
  private static final String CLAVE = "9b1d2c3e-4f50-4a61-8b72-c3d4e5f60718";
  private static final String REF = "PQR-20261208-00000021";
  private static final String EXPIRADA = "Su sesión expiró o no es válida. Inicie sesión nuevamente.";
  private static final String TOKEN_INVALIDO = "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido\"}";

  private static final String ESTABLECIMIENTO = "{\"idEstablecimiento\":7,\"nombre\":\"Farmacia Sana\","
      + "\"ruc\":\"1790099999001\",\"direccion\":\"Av. Colón E4-12, Quito\",\"telefono\":\"022999888\","
      + "\"correo\":\"info@sana.ec\",\"cuentaReceptora\":\"00100006\",\"estadoEstablecimiento\":\"ACTIVO\","
      + "\"empleadoRegistro\":\"cajero\",\"fechaRegistro\":\"2026-12-08T10:15:00\",\"contenidoQr\":\"" + QR + "\"}";

  private static final String PAGO = "{\"referencia\":\"" + REF + "\",\"fecha\":\"2026-12-08T10:30:00\","
      + "\"comercio\":\"Supermercado TuMonster\",\"ruc\":\"1790012345001\",\"cuentaOrigen\":\"00100001\","
      + "\"importe\":24.50,\"moneda\":\"USD\",\"estadoPago\":\"PAGADO\",\"numeroMovimiento\":21,"
      + "\"nuevoSaldo\":1225.50}";

  private FakeRestServer server;
  private PagoQrService service;

  @BeforeEach
  void setUp() throws Exception {
    server = FakeRestServer.start();
    service = new PagoQrService(server.baseUrl(), Duration.ofMillis(500));
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private void assertRoute(String ruta) {
    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/PagoQr/" + ruta, server.lastPath());
  }

  // ===== registrarEstablecimiento =====

  @Test
  void registrarEstablecimientoSendsEveryFieldAndMapsTheMerchant() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Establecimiento registrado correctamente\","
        + "\"establecimiento\":" + ESTABLECIMIENTO + "}");

    RegistroEstablecimiento r = service.registrarEstablecimiento("t1", "Farmacia Sana", "1790099999001",
        "Av. Colón E4-12, Quito", "022999888", "info@sana.ec", "00100006");

    assertRoute("registrarEstablecimiento");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("Farmacia Sana", body.getString("nombre"));
    assertEquals("1790099999001", body.getString("ruc"));
    assertEquals("Av. Colón E4-12, Quito", body.getString("direccion"));
    assertEquals("022999888", body.getString("telefono"));
    assertEquals("info@sana.ec", body.getString("correo"));
    assertEquals("00100006", body.getString("cuentaReceptora"));
    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("Establecimiento registrado correctamente", r.mensaje());
    Establecimiento e = r.getEstablecimiento();
    assertEquals(7, e.getId());
    assertEquals("Farmacia Sana", e.getNombre());
    assertEquals("1790099999001", e.getRuc());
    assertEquals("Av. Colón E4-12, Quito", e.getDireccion());
    assertEquals("022999888", e.getTelefono());
    assertEquals("info@sana.ec", e.getCorreo());
    assertEquals("00100006", e.getCuentaReceptora());
    assertEquals("ACTIVO", e.getEstado());
    assertTrue(e.isActivo());
    assertEquals("cajero", e.getEmpleadoRegistro());
    assertEquals("08/12/2026 10:15", e.getFechaRegistro());
    assertEquals(QR, e.getContenidoQr());
  }

  @Test
  void registrarEstablecimientoServerErrorIsReturnedAsIs() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Ya existe un establecimiento con ese RUC\"}");

    RegistroEstablecimiento r = service.registrarEstablecimiento("t1", "Otro", "1790012345001", "Quito",
        "", "", "00100007");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("Ya existe un establecimiento con ese RUC", r.mensaje());
    assertNull(r.getEstablecimiento());
  }

  @Test
  void registrarEstablecimiento401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    RegistroEstablecimiento r = service.registrarEstablecimiento("t1", "Otro", "1790012345001", "Quito",
        "", "", "00100007");

    assertEquals(EstadosEnum.SESION_EXPIRADA, r.estado());
    assertEquals(EXPIRADA, r.mensaje());
    assertNull(r.getEstablecimiento());
  }

  // ===== listarEstablecimientos =====

  @Test
  void listarEstablecimientosSendsTheTokenAndMapsEveryMerchant() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de establecimientos exitosa\","
        + "\"establecimientos\":[" + ESTABLECIMIENTO + ",{\"idEstablecimiento\":8,\"nombre\":\"Tienda\","
        + "\"estadoEstablecimiento\":\"INACTIVO\",\"contenidoQr\":\"\",\"telefono\":null}]}");

    ListaEstablecimientos lista = service.listarEstablecimientos("t1");

    assertRoute("listarEstablecimientos");
    assertEquals("t1", server.lastBody().getString("token"));
    assertEquals(EstadosEnum.OK, lista.estado());
    assertEquals("Consulta de establecimientos exitosa", lista.mensaje());
    assertFalse(lista.isSinEstablecimientos());
    assertEquals(2, lista.getEstablecimientos().size());
    assertEquals("Farmacia Sana", lista.getEstablecimientos().get(0).getNombre());
    Establecimiento inactivo = lista.getEstablecimientos().get(1);
    assertEquals(8, inactivo.getId());
    assertFalse(inactivo.isActivo());
    // A missing or null field is shown empty, never as "null"
    assertEquals("", inactivo.getTelefono());
    assertEquals("", inactivo.getRuc());
    assertEquals("", inactivo.getFechaRegistro());
  }

  @Test
  void listarEstablecimientosWithoutMerchantsIsEmpty() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de establecimientos exitosa\","
        + "\"establecimientos\":[]}");

    ListaEstablecimientos lista = service.listarEstablecimientos("t1");

    assertEquals(EstadosEnum.OK, lista.estado());
    assertTrue(lista.isSinEstablecimientos());
  }

  @Test
  void listarEstablecimientosByAClienteReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Operación no permitida para su perfil\"}");

    ListaEstablecimientos lista = service.listarEstablecimientos("t1");

    assertEquals(EstadosEnum.ERROR, lista.estado());
    assertEquals("Operación no permitida para su perfil", lista.mensaje());
    assertTrue(lista.isSinEstablecimientos());
  }

  // ===== consultarQr =====

  @Test
  void consultarQrSendsTheContentAndReturnsOnlyThePublicMerchantData() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Código QR válido\",\"comercio\":{"
        + "\"nombre\":\"Supermercado TuMonster\",\"ruc\":\"1790012345001\","
        + "\"direccion\":\"Av. 10 de Agosto N25-50, Quito\",\"contenidoQr\":\"" + QR + "\"}}");

    ConsultaQr c = service.consultarQr("t1", QR);

    assertRoute("consultarQr");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals(QR, body.getString("contenidoQr"));
    assertEquals(EstadosEnum.OK, c.estado());
    assertEquals("Código QR válido", c.mensaje());
    ConsultaQr.Comercio comercio = c.getComercio();
    assertEquals("Supermercado TuMonster", comercio.getNombre());
    assertEquals("1790012345001", comercio.getRuc());
    assertEquals("Av. 10 de Agosto N25-50, Quito", comercio.getDireccion());
    assertEquals(QR, comercio.getContenidoQr());
  }

  // QR03: an inactive code is rejected with the server message
  @Test
  void consultarQrOfAnInactiveCodeReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"El código QR no se encuentra activo\"}");

    ConsultaQr c = service.consultarQr("t1", QR);

    assertEquals(EstadosEnum.ERROR, c.estado());
    assertEquals("El código QR no se encuentra activo", c.mensaje());
    assertNull(c.getComercio());
  }

  @Test
  void consultarQrOkWithoutMerchantIsAnError() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Código QR válido\"}");

    ConsultaQr c = service.consultarQr("t1", QR);

    assertEquals(EstadosEnum.ERROR, c.estado());
    assertEquals("No se pudo consultar el código QR", c.mensaje());
    assertNull(c.getComercio());
  }

  @Test
  void consultarQr401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    ConsultaQr c = service.consultarQr("t1", QR);

    assertEquals(EstadosEnum.SESION_EXPIRADA, c.estado());
    assertEquals(EXPIRADA, c.mensaje());
  }

  // ===== pagarQr =====

  @Test
  void pagarQrSendsAmountAndKeyAndMapsTheReceipt() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Pago realizado correctamente\",\"pago\":" + PAGO + "}");

    ResultadoPago r = service.pagarQr("t1", QR, new BigDecimal("24.50"), CLAVE);

    assertRoute("pagarQr");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals(QR, body.getString("contenidoQr"));
    assertEquals(0, new BigDecimal("24.50").compareTo(body.getBigDecimal("importe")));
    assertEquals(CLAVE, body.getString("claveIdempotencia"));
    // The source account is never sent: the server takes it from the token
    assertFalse(body.has("cuenta"));
    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("Pago realizado correctamente", r.mensaje());
    Pago p = r.getPago();
    assertEquals(REF, p.getReferencia());
    assertEquals("08/12/2026 10:30", p.getFecha());
    assertEquals("Supermercado TuMonster", p.getComercio());
    assertEquals("1790012345001", p.getRuc());
    assertEquals("00100001", p.getCuentaOrigen());
    assertEquals(0, new BigDecimal("24.50").compareTo(p.getImporte()));
    assertEquals("24.50 USD", p.getImporteFormateado());
    assertEquals("USD", p.getMoneda());
    assertEquals("PAGADO", p.getEstado());
    assertTrue(p.isPagado());
    assertFalse(p.isAnulado());
    assertEquals("000021", p.getNumeroMovimiento());
    assertEquals("1,225.50 USD", p.getNuevoSaldoFormateado());
    assertEquals("", p.getAnuladoPor());
    assertEquals("", p.getFechaAnulacion());
  }

  @Test
  void pagarQrWithARepeatedKeyReturnsTheOriginalPayment() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"El pago ya fue registrado anteriormente\","
        + "\"pago\":" + PAGO + "}");

    ResultadoPago r = service.pagarQr("t1", QR, new BigDecimal("24.50"), CLAVE);

    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("El pago ya fue registrado anteriormente", r.mensaje());
    assertEquals(REF, r.getPago().getReferencia());
  }

  // QR10: insufficient balance, the server message as is
  @Test
  void pagarQrWithInsufficientBalanceReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Saldo insuficiente\"}");

    ResultadoPago r = service.pagarQr("t1", QR, new BigDecimal("5000"), CLAVE);

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("Saldo insuficiente", r.mensaje());
    assertNull(r.getPago());
  }

  @Test
  void pagarQrOkWithoutReceiptIsAnError() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Pago realizado correctamente\"}");

    ResultadoPago r = service.pagarQr("t1", QR, BigDecimal.TEN, CLAVE);

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("No se pudo registrar el pago", r.mensaje());
    assertNull(r.getPago());
  }

  @Test
  void pagarQr401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    ResultadoPago r = service.pagarQr("t1", QR, BigDecimal.TEN, CLAVE);

    assertEquals(EstadosEnum.SESION_EXPIRADA, r.estado());
    assertEquals(EXPIRADA, r.mensaje());
  }

  @Test
  void pagarQrAnsweredTooLateWarnsThatThePaymentMayExist() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Pago realizado correctamente\",\"pago\":" + PAGO + "}");
    server.delay(2000);

    ResultadoPago r = service.pagarQr("t1", QR, BigDecimal.TEN, CLAVE);

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("El servidor no respondió a tiempo. La operación pudo haberse registrado: "
        + "verifique el historial de pagos antes de volver a intentarlo", r.mensaje());
  }

  @Test
  void serverDownReturnsConnectionErrorWithEndpoint() throws Exception {
    String base = FakeRestServer.unreachableBaseUrl();

    ResultadoPago r = new PagoQrService(base, Duration.ofMillis(500)).pagarQr("t1", QR, BigDecimal.TEN, CLAVE);

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("No se pudo conectar con el servidor: " + base + "/api/PagoQr/pagarQr", r.mensaje());
    assertNull(r.getPago());
  }

  // ===== consultarPago =====

  @Test
  void consultarPagoOfAReversedPaymentMapsTheAudit() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de pago exitosa\",\"pago\":{"
        + "\"referencia\":\"PQR-20261202-00000015\",\"fecha\":\"2026-12-02T16:30:00\","
        + "\"comercio\":\"Supermercado TuMonster\",\"ruc\":\"1790012345001\",\"cuentaOrigen\":\"00100001\","
        + "\"importe\":12.00,\"moneda\":\"USD\",\"estadoPago\":\"ANULADO\",\"numeroMovimiento\":15,"
        + "\"anuladoPor\":\"cajero\",\"motivoAnulacion\":\"Cobro duplicado\","
        + "\"fechaAnulacion\":\"2026-12-02T16:45:00\"}}");

    ResultadoPago r = service.consultarPago("t1", "PQR-20261202-00000015");

    assertRoute("consultarPago");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("PQR-20261202-00000015", body.getString("referencia"));
    assertEquals(EstadosEnum.OK, r.estado());
    Pago p = r.getPago();
    assertEquals("ANULADO", p.getEstado());
    assertTrue(p.isAnulado());
    assertFalse(p.isPagado());
    assertEquals("cajero", p.getAnuladoPor());
    assertEquals("Cobro duplicado", p.getMotivoAnulacion());
    assertEquals("02/12/2026 16:45", p.getFechaAnulacion());
    // The new balance only comes when paying or reversing
    assertNull(p.getNuevoSaldo());
    assertEquals("", p.getNuevoSaldoFormateado());
  }

  @Test
  void consultarPagoOfAnUnknownReferenceReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"El pago no existe\"}");

    ResultadoPago r = service.consultarPago("t1", "PQR-X");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("El pago no existe", r.mensaje());
    assertNull(r.getPago());
  }

  // ===== historialPagos =====

  @Test
  void historialPagosSendsTheAccountAndListsNewestFirst() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de pagos exitosa\",\"pagos\":["
        + "{\"referencia\":\"PQR-A\",\"numeroMovimiento\":15,\"estadoPago\":\"ANULADO\",\"importe\":12.00},"
        + "{\"referencia\":\"PQR-B\",\"numeroMovimiento\":21,\"estadoPago\":\"PAGADO\",\"importe\":24.50},"
        + "{\"referencia\":\"PQR-C\",\"numeroMovimiento\":3,\"estadoPago\":\"PAGADO\",\"importe\":1.00}]}");

    HistorialPagos h = service.historialPagos("t1", "00100001");

    assertRoute("historialPagos");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(EstadosEnum.OK, h.estado());
    assertFalse(h.isSinPagos());
    assertEquals(List.of("PQR-B", "PQR-A", "PQR-C"),
        h.getPagos().stream().map(Pago::getReferencia).toList());
  }

  @Test
  void historialPagosWithoutPaymentsIsEmpty() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de pagos exitosa\",\"pagos\":[]}");

    HistorialPagos h = service.historialPagos("t1", "");

    assertEquals("", server.lastBody().getString("cuenta"));
    assertEquals(EstadosEnum.OK, h.estado());
    assertTrue(h.isSinPagos());
  }

  @Test
  void historialPagos401MeansExpiredSession() {
    server.answer(401, TOKEN_INVALIDO);

    HistorialPagos h = service.historialPagos("t1", "");

    assertEquals(EstadosEnum.SESION_EXPIRADA, h.estado());
    assertEquals(EXPIRADA, h.mensaje());
    assertTrue(h.isSinPagos());
  }

  // ===== anularPago =====

  @Test
  void anularPagoSendsTheReasonAndMapsTheReversedPayment() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Pago anulado correctamente\",\"pago\":{"
        + "\"referencia\":\"" + REF + "\",\"estadoPago\":\"ANULADO\",\"numeroMovimiento\":21,"
        + "\"importe\":24.50,\"nuevoSaldo\":1250.00,\"anuladoPor\":\"cajero\","
        + "\"motivoAnulacion\":\"Error de cobro\",\"fechaAnulacion\":\"2026-12-08T11:00:00\"}}");

    ResultadoPago r = service.anularPago("t1", REF, "Error de cobro");

    assertRoute("anularPago");
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals(REF, body.getString("referencia"));
    assertEquals("Error de cobro", body.getString("motivo"));
    assertEquals(EstadosEnum.OK, r.estado());
    assertEquals("Pago anulado correctamente", r.mensaje());
    assertEquals("ANULADO", r.getPago().getEstado());
    assertEquals("Error de cobro", r.getPago().getMotivoAnulacion());
    assertEquals("1,250.00 USD", r.getPago().getNuevoSaldoFormateado());
  }

  // S15: a payment can be reversed only once
  @Test
  void anularPagoTwiceReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"El pago ya fue anulado\"}");

    ResultadoPago r = service.anularPago("t1", REF, "Otra vez");

    assertEquals(EstadosEnum.ERROR, r.estado());
    assertEquals("El pago ya fue anulado", r.mensaje());
    assertNull(r.getPago());
  }
}
