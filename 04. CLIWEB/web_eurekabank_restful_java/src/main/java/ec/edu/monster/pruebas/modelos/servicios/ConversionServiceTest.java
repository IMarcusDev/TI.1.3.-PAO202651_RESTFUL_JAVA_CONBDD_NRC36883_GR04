package ec.edu.monster.modelos.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.fakes.FakeRestServer;
import ec.edu.monster.modelos.dto.Conversion;
import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.ListaMonedas;
import ec.edu.monster.modelos.dto.ResultadoConversion;
import java.math.BigDecimal;
import java.time.Duration;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Calls the real ConversionService against a fake RESTful server: the rate always comes from the
 * server, the web client never calls the rates API.
 */
class ConversionServiceTest {
  private static final String CONVERSION_OK = "{\"estado\":\"OK\","
      + "\"mensaje\":\"Conversión realizada correctamente\",\"importe\":20.00,\"monedaOrigen\":\"USD\","
      + "\"monedaDestino\":\"EUR\",\"tasa\":0.92404,\"importeConvertido\":18.48,"
      + "\"fechaTasa\":\"2026-12-12\",\"saldoRestante\":480.00,\"proveedor\":\"Frankfurter\"}";

  private FakeRestServer server;
  private ConversionService service;

  @BeforeEach
  void setUp() throws Exception {
    server = FakeRestServer.start();
    service = new ConversionService(server.baseUrl(), Duration.ofMillis(500));
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  @Test
  void listarMonedasPostsAnEmptyBodyAndReadsCodesAndNames() {
    server.answer(200, "{\"estado\":\"OK\",\"mensaje\":\"Monedas disponibles\",\"monedas\":["
        + "{\"codigo\":\"EUR\",\"nombre\":\"Euro\"},{\"codigo\":\"JPY\",\"nombre\":\"Yen japonés\"},"
        + "{\"codigo\":\"\",\"nombre\":\"sin código\"}]}");

    ListaMonedas monedas = service.listarMonedas();

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Conversion/listarMonedas", server.lastPath());
    assertTrue(server.lastBody().isEmpty());
    assertTrue(monedas.isOk());
    assertEquals(2, monedas.getMonedas().size());
    assertEquals("EUR (Euro)", monedas.getMonedas().get(0).getEtiqueta());
    assertTrue(monedas.contiene("JPY"));
    assertFalse(monedas.contiene("USD"));
  }

  @Test
  void listarMonedasServerDownReturnsAnErrorWithoutCurrencies() throws Exception {
    ConversionService caido = new ConversionService(FakeRestServer.unreachableBaseUrl(),
        Duration.ofMillis(500));

    ListaMonedas monedas = caido.listarMonedas();

    assertEquals(EstadosEnum.ERROR, monedas.estado());
    assertTrue(monedas.getMensaje().startsWith("No se pudo conectar con el servidor"));
    assertTrue(monedas.getMonedas().isEmpty());
  }

  @Test
  void convertirMontoPostsTokenAccountAmountAndCurrency() {
    server.answer(200, CONVERSION_OK);

    ResultadoConversion resultado =
        service.convertirMonto("t1", "00100001", new BigDecimal("20.00"), "EUR");

    assertEquals("POST " + FakeRestServer.CONTEXT + "/api/Conversion/convertirMonto", server.lastPath());
    JSONObject body = server.lastBody();
    assertEquals("t1", body.getString("token"));
    assertEquals("00100001", body.getString("cuenta"));
    assertEquals(0, new BigDecimal("20.00").compareTo(body.getBigDecimal("importe")));
    assertEquals("EUR", body.getString("monedaDestino"));

    assertTrue(resultado.isOk());
    assertEquals("Conversión realizada correctamente", resultado.getMensaje());
    Conversion c = resultado.getConversion();
    assertEquals("18.48", c.getImporteConvertidoFormateado());
    assertEquals("0.92404", c.getTasaFormateada());
    assertEquals("12/12/2026", c.getFechaTasaFormateada());
    assertEquals("480.00 USD", c.getSaldoRestanteFormateado());
    assertEquals("Frankfurter", c.getProveedor());
    assertEquals("20.00 USD = 18.48 EUR (tasa 0.92404 al 12/12/2026). Valor referencial.",
        c.getResumen());
  }

  @Test
  void convertirMontoRejectedKeepsTheServerMessage() {
    server.answer(400, "{\"estado\":\"ERROR\","
        + "\"mensaje\":\"No fue posible obtener el tipo de cambio, intente más tarde\"}");

    ResultadoConversion resultado =
        service.convertirMonto("t1", "00100001", BigDecimal.TEN, "GBP");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("No fue posible obtener el tipo de cambio, intente más tarde", resultado.getMensaje());
    assertNull(resultado.getConversion());
  }

  @Test
  void convertirMonto401MeansExpiredSession() {
    server.answer(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

    ResultadoConversion resultado =
        service.convertirMonto("viejo", "00100001", BigDecimal.TEN, "EUR");

    assertEquals(EstadosEnum.SESION_EXPIRADA, resultado.estado());
    assertFalse(resultado.isOk());
  }

  @Test
  void convertirMontoTooLateAsksToTryAgain() {
    server.delay(1500);

    ResultadoConversion resultado =
        service.convertirMonto("t1", "00100001", BigDecimal.TEN, "EUR");

    assertEquals(EstadosEnum.ERROR, resultado.estado());
    assertEquals("El servidor no respondió a tiempo. Intente nuevamente", resultado.getMensaje());
  }
}
