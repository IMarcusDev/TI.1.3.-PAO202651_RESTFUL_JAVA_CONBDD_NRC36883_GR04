package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Moneda;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.ConversionRestRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

// revisado y aprobado por Marcos Escobar
/** Recurso Conversion con un transporte falso: nunca se llama a Frankfurter desde el teléfono. */
public class ConversionRestRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_RESTFul/api/";

    private static ConversionRestRepositorio repositorio(TransporteFalso transporte) {
        return new ConversionRestRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void listarMonedas_leeCodigosYNombresSinToken() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Consulta de monedas exitosa\","
                + "\"monedas\":[{\"codigo\":\"EUR\",\"nombre\":\"Euro\"},{\"codigo\":\"JPY\",\"nombre\":\"Yen japonés\"}]}");

        Resultado<List<Moneda>> resultado = repositorio(transporte).listarMonedas();

        assertTrue(resultado.isExito());
        assertEquals(2, resultado.getDatos().size());
        assertEquals("JPY (Yen japonés)", resultado.getDatos().get(1).getEtiqueta());
        assertEquals(URL_BASE + "Conversion/listarMonedas", transporte.ultimaUrl());
        assertFalse(new JSONObject(transporte.ultimoCuerpo()).has("token"));
    }

    @Test
    public void convertirMonto_enviaLosParametrosYLeeLaConversion() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Conversión realizada correctamente\","
                + "\"importe\":20.00,\"monedaOrigen\":\"USD\",\"monedaDestino\":\"EUR\",\"tasa\":0.92404,"
                + "\"importeConvertido\":18.48,\"fechaTasa\":\"2026-12-12\",\"saldoRestante\":480.00,\"proveedor\":\"Frankfurter\"}");

        Resultado<Conversion> resultado = repositorio(transporte)
                .convertirMonto("tok", "00100001", new BigDecimal("20.00"), "EUR");

        assertTrue(resultado.isExito());
        Conversion c = resultado.getDatos();
        assertEquals(0, new BigDecimal("18.48").compareTo(c.getImporteConvertido()));
        assertEquals(0, new BigDecimal("0.92404").compareTo(c.getTasa()));
        assertEquals("2026-12-12", c.getFechaTasa());
        assertEquals(0, new BigDecimal("480").compareTo(c.getSaldoRestante()));
        assertEquals("Frankfurter", c.getProveedor());
        assertEquals("EUR", c.equivalente().getMoneda());
        assertEquals(URL_BASE + "Conversion/convertirMonto", transporte.ultimaUrl());
        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals("tok", cuerpo.getString("token"));
        assertEquals("00100001", cuerpo.getString("cuenta"));
        assertEquals("EUR", cuerpo.getString("monedaDestino"));
        assertTrue(cuerpo.get("importe") instanceof Number);
        assertEquals(0, new BigDecimal("20").compareTo(new BigDecimal(cuerpo.get("importe").toString())));
    }

    @Test
    public void sinTasa_muestraElMensajeDelServidor() {
        TransporteFalso transporte = TransporteFalso.responde(400,
                "{\"estado\":\"ERROR\",\"mensaje\":\"No fue posible obtener el tipo de cambio, intente más tarde\"}");

        Resultado<Conversion> resultado = repositorio(transporte).convertirMonto("tok", "00100001", BigDecimal.TEN, "EUR");

        assertFalse(resultado.isExito());
        assertEquals("No fue posible obtener el tipo de cambio, intente más tarde", resultado.getMensaje());
    }

    @Test
    public void tokenInvalido_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(401,
                "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido o sesión expirada\"}");

        assertTrue(repositorio(transporte).convertirMonto("viejo", "00100001", BigDecimal.TEN, "EUR").isSesionExpirada());
    }

    @Test
    public void servidorCaido_noRompeLaPantalla() {
        Resultado<List<Moneda>> resultado = repositorio(TransporteFalso.lanza(new IOException("sin servidor"))).listarMonedas();

        assertFalse(resultado.isExito());
        assertFalse(resultado.getMensaje().isEmpty());
    }
}
