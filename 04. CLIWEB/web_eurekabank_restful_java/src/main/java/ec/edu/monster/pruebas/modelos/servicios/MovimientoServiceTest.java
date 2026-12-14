package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.fakes.FakeRestServer;
import ec.edu.monster.modelos.dto.Cotizacion;
import ec.edu.monster.modelos.dto.DatosCliente;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.HistorialCuenta;
import ec.edu.monster.modelos.dto.MovimientoResultado;
import java.math.BigDecimal;
import java.time.Duration;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Calls the real MovimientoService against a fake RESTful server. */
class MovimientoServiceTest {
  private static final String OK = "{\"estado\":\"OK\",\"mensaje\":\"Registrado correctamente\","
      + "\"numeroMovimiento\":42,\"nuevoSaldo\":1250.50}";

  private FakeRestServer server;
  private MovimientoService service;

  @BeforeEach
  void setUp() throws Exception {
    server = FakeRestServer.start();
    service = new MovimientoService(server.baseUrl(), Duration.ofMillis(500));
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  @Test
  void depositoPostsTokenAccountAndAmount() {
    server.answer(200, OK);

    MovimientoResultado resultado = service.deposito("t1", "00100001", new BigDecimal("150.50"));

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/registrarDeposito", server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(0, new BigDecimal("150.50").compareTo(body.getBigDecimal("importe")));
    assertFalse(body.has("clave"));
    assertEquals(EstadosEnum.OK, resultado.estado());
    assertEquals("Registrado correctamente", resultado.mensaje());
    assertEquals(42, resultado.numeroMovimiento());
    assertEquals(0, new BigDecimal("1250.50").compareTo(resultado.nuevoSaldo()));
  }

  @Test
  void retiroPostsTheAccountKey() {
    server.answer(200, OK);

    MovimientoResultado resultado = service.retiro("t1", "00100001", new BigDecimal("20"), "123456");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/registrarRetiro", server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(0, new BigDecimal("20").compareTo(body.getBigDecimal("importe")));
    assertEquals("123456", body.getString("clave"));
    assertEquals(EstadosEnum.OK, resultado.estado());
  }

  @Test
  void transferenciaPostsBothAccountsAndTheKey() {
    server.answer(200, OK);

    MovimientoResultado resultado =
        service.transferencia("t1", "00100001", "00200002", new BigDecimal("75.25"), "123456");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/registrarTransferencia",
        server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuentaOrigen"));
    assertEquals("00200002", body.getString("cuentaDestino"));
    assertEquals(0, new BigDecimal("75.25").compareTo(body.getBigDecimal("importe")));
    assertEquals("123456", body.getString("clave"));
    assertEquals(EstadosEnum.OK, resultado.estado());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void cotizarTransferenciaPostsTheDataWithoutKeyAndReadsTheQuote() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Cotización obtenida\",\"conversion\":true,"
        + "\"importe\":20.00,\"monedaOrigen\":\"USD\",\"monedaDestino\":\"EUR\",\"tasa\":0.8625,"
        + "\"fechaTasa\":\"2026-12-11\",\"importeConvertido\":17.25,\"proveedor\":\"Frankfurter\"}");

    Cotizacion cotizacion =
        service.cotizarTransferencia("t1", "00100001", "00200001", new BigDecimal("20.00"));

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/cotizarTransferencia",
        server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuentaOrigen"));
    assertEquals("00200001", body.getString("cuentaDestino"));
    assertEquals(0, new BigDecimal("20.00").compareTo(body.getBigDecimal("importe")));
    assertFalse(body.has("clave"));
    assertTrue(cotizacion.isOk());
    assertTrue(cotizacion.isConversion());
    assertEquals("USD", cotizacion.getMonedaOrigen());
    assertEquals("EUR", cotizacion.getMonedaDestino());
    assertEquals("20.00 USD", cotizacion.getImporteFormateado());
    assertEquals("17.25 EUR", cotizacion.getImporteConvertidoFormateado());
    assertEquals("0.8625", cotizacion.getTasaFormateada());
    assertEquals("11/12/2026", cotizacion.getFechaTasaFormateada());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void cotizarTransferenciaBetweenAccountsOfTheSameCurrencyHasNoConversion() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Cotización obtenida\",\"conversion\":false,"
        + "\"importe\":5000,\"monedaOrigen\":\"JPY\",\"monedaDestino\":\"JPY\","
        + "\"importeConvertido\":5000}");

    Cotizacion cotizacion =
        service.cotizarTransferencia("t1", "00200002", "00200005", new BigDecimal("5000"));

    assertTrue(cotizacion.isOk());
    assertFalse(cotizacion.isConversion());
    assertEquals("5,000 JPY", cotizacion.getImporteFormateado());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void cotizarTransferenciaRejectedReturnsServerMessage() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"El importe en JPY no admite decimales\"}");

    Cotizacion cotizacion =
        service.cotizarTransferencia("t1", "00200002", "00200004", new BigDecimal("100.50"));

    assertFalse(cotizacion.isOk());
    assertEquals(EstadosEnum.ERROR, cotizacion.estado());
    assertEquals("El importe en JPY no admite decimales", cotizacion.getMensaje());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void cotizarTransferencia401MeansExpiredSession() {
    server.answer(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

    Cotizacion cotizacion = service.cotizarTransferencia("t1", "00100001", "00200001", BigDecimal.TEN);

    assertEquals(EstadosEnum.SESION_EXPIRADA, cotizacion.estado());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void transferenciaBetweenCurrenciesReadsTheCreditedAmountAndTheRate() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Transferencia registrada correctamente\","
        + "\"numeroMovimiento\":43,\"nuevoSaldo\":460.00,\"conversion\":true,"
        + "\"monedaOrigen\":\"USD\",\"monedaDestino\":\"EUR\",\"tasa\":0.8625,"
        + "\"importeConvertido\":17.25,\"fechaTasa\":\"2026-12-11\"}");

    MovimientoResultado resultado =
        service.transferencia("t1", "00100001", "00200001", new BigDecimal("20.00"), "");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/registrarTransferencia",
        server.lastPath());
    assertFalse(server.lastBody().has("monedaDestino"));
    assertEquals(EstadosEnum.OK, resultado.estado());
    assertEquals(43, resultado.numeroMovimiento());
    assertTrue(resultado.conversion());
    assertEquals("USD", resultado.monedaOrigen());
    assertEquals("17.25 EUR", resultado.acreditado());
    assertEquals("0.8625 al 11/12/2026", resultado.tasa());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void transferenciaWithoutConversionHasNoCreditedAmount() {
    server.answer(200, OK);

    MovimientoResultado resultado =
        service.transferencia("t1", "00100001", "00100002", BigDecimal.TEN, "");

    assertFalse(resultado.conversion());
    assertEquals("", resultado.acreditado());
    assertEquals("", resultado.tasa());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void consultarMovimientosShowsAmountsInTheAccountCurrencyAndTheCounterpart() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de movimientos exitosa\","
        + "\"cuenta\":{\"numeroCuenta\":\"00200001\",\"titular\":\"Eva\",\"moneda\":\"EUR\","
        + "\"saldo\":267.25,\"estadoCuenta\":\"ACTIVO\"},"
        + "\"movimientos\":[{\"numeroMovimiento\":9,\"fecha\":\"2026-12-12T10:00:00\","
        + "\"tipoMovimiento\":\"Transferencia\",\"accion\":\"INGRESO\",\"importe\":17.25,"
        + "\"cuentaReferencia\":\"00200004\",\"importeOrigen\":20.00,\"monedaOrigen\":\"USD\","
        + "\"monedaDestino\":\"EUR\",\"importeConvertido\":17.25,"
        + "\"tasa\":0.8625,\"fechaTasa\":\"2026-12-11\"},"
        + "{\"numeroMovimiento\":8,\"fecha\":\"2026-12-11T10:00:00\",\"tipoMovimiento\":\"Depósito\","
        + "\"accion\":\"INGRESO\",\"importe\":250.00,\"cuentaReferencia\":null}]}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "00200001");

    assertEquals("267.25 EUR", resultado.cuenta().saldoFormateado());
    assertEquals("17.25 EUR", resultado.movimientos().get(0).importeFormateado());
    assertEquals("Enviado 20.00 USD → recibido 17.25 EUR, tasa 0.8625 al 11/12/2026",
        resultado.movimientos().get(0).getEquivalente());
    assertEquals("250.00 EUR", resultado.movimientos().get(1).importeFormateado());
    assertEquals("", resultado.movimientos().get(1).getEquivalente());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void consultarMovimientosOfAJpyAccountHasNoDecimals() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de movimientos exitosa\","
        + "\"cuenta\":{\"numeroCuenta\":\"00200002\",\"titular\":\"Kenji\",\"moneda\":\"JPY\","
        + "\"saldo\":30000,\"estadoCuenta\":\"ACTIVO\"},"
        + "\"movimientos\":[{\"numeroMovimiento\":7,\"fecha\":\"2026-12-10T10:00:00\","
        + "\"tipoMovimiento\":\"Depósito\",\"accion\":\"INGRESO\",\"importe\":30000}]}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "00200002");

    assertEquals("30,000 JPY", resultado.cuenta().saldoFormateado());
    assertEquals("30,000 JPY", resultado.movimientos().get(0).importeFormateado());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void monedaDeCuentaReadsTheCurrencyOfTheAccount() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de movimientos exitosa\","
        + "\"cuenta\":{\"numeroCuenta\":\"00200002\",\"titular\":\"Kenji\",\"moneda\":\"jpy\","
        + "\"saldo\":30000,\"estadoCuenta\":\"ACTIVO\"},\"movimientos\":[]}");

    assertEquals("JPY", service.monedaDeCuenta("t1", "00200002"));
    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/consultarMovimientos",
        server.lastPath());
  }

  // revisado y aprobado por Marcos Escobar
  @Test
  void monedaDeCuentaIsNullWhenTheAccountCannotBeRead() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"La cuenta no existe\"}");

    assertNull(service.monedaDeCuenta("t1", "99999999"));
  }

  @Test
  void rejectedOperationReturnsServerMessage() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"Saldo insuficiente\",\"numeroMovimiento\":0}");

    MovimientoResultado resultado = service.retiro("t1", "00100001", BigDecimal.TEN, "123456");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("Saldo insuficiente", resultado.mensaje());
  }

  @Test
  void emptyServerMessageGetsADefault() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"\"}");

    MovimientoResultado resultado = service.deposito("t1", "00100001", BigDecimal.TEN);

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("Error del servidor", resultado.mensaje());
  }

  @Test
  void unauthorizedMeansExpiredSession() {
    server.answer(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

    MovimientoResultado resultado = service.deposito("t1", "00100001", BigDecimal.TEN);

    assertEquals(EstadosEnum.SESION_EXPIRADA, resultado.estado());
    assertEquals("Su sesión expiró o no es válida. Inicie sesión nuevamente.", resultado.mensaje());
  }

  @Test
  void okWithoutMovementNumberIsAnError() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Registrado\"}");

    MovimientoResultado resultado = service.deposito("t1", "00100001", BigDecimal.TEN);

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("El servidor no devolvió el número de movimiento", resultado.mensaje());
  }

  @Test
  void answerTooLateWarnsThatTheOperationMayExist() {
    server.answer(200, OK);
    server.delay(2000);

    MovimientoResultado resultado = service.deposito("t1", "00100001", BigDecimal.TEN);

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("El servidor no respondió a tiempo. La operación pudo haberse registrado: "
        + "verifique el saldo antes de volver a intentarlo", resultado.mensaje());
  }

  @Test
  void serverDownReturnsConnectionErrorWithEndpoint() throws Exception {
    String base = FakeRestServer.unreachableBaseUrl();

    MovimientoResultado resultado = new MovimientoService(base, Duration.ofMillis(500))
        .deposito("t1", "00100001", BigDecimal.TEN);

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("No se pudo conectar con el servidor: " + base + "/api/Movimiento/registrarDeposito",
        resultado.mensaje());
  }

  @Test
  void consultarMovimientosPostsTokenAndAccount() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de movimientos exitosa\","
        + "\"cuenta\":{\"numeroCuenta\":\"00100001\",\"titular\":\"Carlos Ruiz\",\"moneda\":\"USD\","
        + "\"saldo\":1250.00,\"estadoCuenta\":\"ACTIVO\"},"
        + "\"movimientos\":[{\"numeroMovimiento\":6,\"fecha\":\"2026-11-03T09:15:00\","
        + "\"tipoMovimiento\":\"Depósito\",\"accion\":\"INGRESO\",\"importe\":200.00,\"cuentaReferencia\":\"\"}]}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "00100001");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Movimiento/consultarMovimientos", server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(EstadosEnum.OK, resultado.estado());
    assertEquals("Consulta de movimientos exitosa", resultado.mensaje());
    assertEquals("00100001", resultado.cuenta().numero());
    assertEquals("Carlos Ruiz", resultado.cuenta().titular());
    assertEquals("USD", resultado.cuenta().moneda());
    assertEquals(0, new BigDecimal("1250.00").compareTo(resultado.cuenta().saldo()));
    assertEquals("ACTIVO", resultado.cuenta().estado());
    assertEquals("1,250.00 USD", resultado.cuenta().saldoFormateado());
    assertFalse(resultado.sinMovimientos());
    assertEquals(1, resultado.movimientos().size());

    HistorialCuenta.MovimientoConsultado m = resultado.movimientos().get(0);
    assertEquals("000006", m.numero());
    assertEquals("03/11/2026 09:15", m.fecha());
    assertEquals("Depósito", m.tipo());
    assertEquals("INGRESO", m.accion());
    assertTrue(m.esIngreso());
    assertEquals(0, new BigDecimal("200.00").compareTo(m.importe()));
    assertEquals("200.00 USD", m.importeFormateado());
    assertEquals("-", m.referencia());
  }

  @Test
  void consultarMovimientosEmptyListIsOk() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de movimientos exitosa\","
        + "\"cuenta\":{\"numeroCuenta\":\"00100004\",\"titular\":\"Ana Gómez\",\"moneda\":\"USD\","
        + "\"saldo\":0.00,\"estadoCuenta\":\"ACTIVO\"},"
        + "\"movimientos\":[]}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "00100004");

    assertEquals(EstadosEnum.OK, resultado.estado());
    assertTrue(resultado.sinMovimientos());
    assertEquals(0, resultado.movimientos().size());
  }

  @Test
  void consultarMovimientosServerErrorReturnsMessage() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"La cuenta no existe\"}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "99999999");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("La cuenta no existe", resultado.mensaje());
  }

  @Test
  void consultarMovimientos401MeansExpiredSession() {
    server.answer(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

    HistorialCuenta resultado = service.consultarMovimientos("t1", "00100001");

    assertEquals(EstadosEnum.SESION_EXPIRADA, resultado.estado());
    assertEquals("Su sesión expiró o no es válida. Inicie sesión nuevamente.", resultado.mensaje());
  }

  @Test
  void consultarClientePostsTokenAndAccountAndMapsClientAndAccount() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Consulta de cliente exitosa\","
        + "\"cliente\":{\"nombre\":\"Ana\",\"apellido\":\"Torres\",\"dni\":\"1712345678\","
        + "\"direccion\":\"Av. Amazonas N24-03, Quito\",\"estadoCliente\":\"ACTIVO\"},"
        + "\"cuenta\":{\"numeroCuenta\":\"00100001\",\"titular\":\"Ana Torres\",\"moneda\":\"USD\","
        + "\"saldo\":1250.00,\"estadoCuenta\":\"ACTIVO\"}}");

    DatosCliente resultado = service.consultarCliente("t1", "00100001");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Cliente/consultarCliente", server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(EstadosEnum.OK, resultado.estado());
    assertEquals("Consulta de cliente exitosa", resultado.mensaje());

    DatosCliente.ClienteConsultado cliente = resultado.getCliente();
    assertEquals("Ana", cliente.getNombre());
    assertEquals("Torres", cliente.getApellido());
    assertEquals("1712345678", cliente.getDni());
    assertEquals("Av. Amazonas N24-03, Quito", cliente.getDireccion());
    assertEquals("ACTIVO", cliente.getEstado());

    HistorialCuenta.CuentaConsultada cuenta = resultado.getCuenta();
    assertEquals("00100001", cuenta.getNumero());
    assertEquals("Ana Torres", cuenta.getTitular());
    assertEquals("USD", cuenta.getMoneda());
    assertEquals(0, new BigDecimal("1250.00").compareTo(cuenta.getSaldo()));
    assertEquals("1,250.00 USD", cuenta.getSaldoFormateado());
    assertEquals("ACTIVO", cuenta.getEstado());
  }

  @Test
  void consultarClienteOfAnUnknownAccountReturnsServerError() {
    server.answer(400, "{\"estado\":\"ERROR\",\"mensaje\":\"La cuenta no existe\"}");

    DatosCliente resultado = service.consultarCliente("t1", "99999999");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("La cuenta no existe", resultado.mensaje());
    assertNull(resultado.getCliente());
    assertNull(resultado.getCuenta());
  }

  @Test
  void consultarCliente401MeansExpiredSession() {
    server.answer(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

    DatosCliente resultado = service.consultarCliente("token-falso", "00100001");

    assertEquals(EstadosEnum.SESION_EXPIRADA, resultado.estado());
    assertEquals("Su sesión expiró o no es válida. Inicie sesión nuevamente.", resultado.mensaje());
    assertNull(resultado.getCliente());
    assertNull(resultado.getCuenta());
  }

  @Test
  void consultarClienteServerDownReturnsConnectionErrorWithEndpoint() throws Exception {
    String base = FakeRestServer.unreachableBaseUrl();

    DatosCliente resultado = new MovimientoService(base, Duration.ofMillis(500))
        .consultarCliente("t1", "00100001");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("No se pudo conectar con el servidor: " + base + "/api/Cliente/consultarCliente",
        resultado.mensaje());
    assertNull(resultado.getCliente());
    assertNull(resultado.getCuenta());
  }
}
