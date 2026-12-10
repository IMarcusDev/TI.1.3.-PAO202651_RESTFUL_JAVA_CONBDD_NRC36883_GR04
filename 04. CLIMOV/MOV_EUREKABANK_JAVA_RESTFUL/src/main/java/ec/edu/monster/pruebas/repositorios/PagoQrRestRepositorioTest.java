package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Comercio;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.PagoQrRestRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

public class PagoQrRestRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_RESTFul/api/";
    private static final String QR = "EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0";
    private static final String ESTABLECIMIENTO = "{\"idEstablecimiento\":1,\"nombre\":\"Tienda Sol\","
            + "\"ruc\":\"1790000000001\",\"direccion\":\"Calle 1\",\"telefono\":\"022222222\",\"correo\":\"sol@mail.com\","
            + "\"cuentaReceptora\":\"00100002\",\"estadoEstablecimiento\":\"ACTIVO\",\"empleadoRegistro\":\"admin\","
            + "\"fechaRegistro\":\"2026-12-10T09:00:00\",\"contenidoQr\":\"" + QR + "\"}";
    private static final String PAGO = "{\"referencia\":\"PQ-1\",\"fecha\":\"2026-12-10T10:00:00\","
            + "\"comercio\":\"Tienda Sol\",\"ruc\":\"1790000000001\",\"cuentaOrigen\":\"00100001\",\"importe\":12.50,"
            + "\"moneda\":\"USD\",\"estadoPago\":\"PAGADO\",\"numeroMovimiento\":42,\"nuevoSaldo\":367.00}";

    private static PagoQrRestRepositorio repositorio(TransporteFalso transporte) {
        return new PagoQrRestRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void registrarEstablecimiento_enviaLosDatosYLeeElQr() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Establecimiento registrado\","
                + "\"establecimiento\":" + ESTABLECIMIENTO + "}");

        Resultado<Establecimiento> r = repositorio(transporte).registrarEstablecimiento("tok", "Tienda Sol",
                "1790000000001", "Calle 1", "022222222", "sol@mail.com", "00100002");

        assertEquals(URL_BASE + "PagoQr/registrarEstablecimiento", transporte.ultimaUrl());
        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals("1790000000001", cuerpo.getString("ruc"));
        assertEquals("00100002", cuerpo.getString("cuentaReceptora"));
        assertTrue(r.isExito());
        assertEquals(QR, r.getDatos().getContenidoQr());
        assertTrue(r.getDatos().estaActivo());
    }

    @Test
    public void listarEstablecimientos_leeCadaElementoDelArreglo() {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"ok\","
                + "\"establecimientos\":[" + ESTABLECIMIENTO + "," + ESTABLECIMIENTO.replace("\"idEstablecimiento\":1",
                "\"idEstablecimiento\":2").replace("ACTIVO", "INACTIVO") + "]}");

        List<Establecimiento> lista = repositorio(transporte).listarEstablecimientos("tok").getDatos();

        assertEquals(2, lista.size());
        assertFalse(lista.get(1).estaActivo());
    }

    @Test
    public void consultarQr_leeElComercio() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"ok\","
                + "\"comercio\":{\"nombre\":\"Tienda Sol\",\"ruc\":\"1790000000001\",\"direccion\":\"Calle 1\","
                + "\"contenidoQr\":\"" + QR + "\"}}");

        Resultado<Comercio> r = repositorio(transporte).consultarQr("tok", QR);

        assertEquals(QR, new JSONObject(transporte.ultimoCuerpo()).getString("contenidoQr"));
        assertEquals("Tienda Sol", r.getDatos().getNombre());
    }

    @Test
    public void pagarQr_enviaElImporteComoNumeroYLaClaveDeIdempotencia() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Pago realizado\","
                + "\"pago\":" + PAGO + "}");

        Resultado<Pago> r = repositorio(transporte).pagarQr("tok", QR, new BigDecimal("12.50"), "clave-1");

        assertEquals(URL_BASE + "PagoQr/pagarQr", transporte.ultimaUrl());
        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertTrue(cuerpo.get("importe") instanceof Number);
        assertEquals(0, new BigDecimal("12.50").compareTo(new BigDecimal(cuerpo.get("importe").toString())));
        assertEquals("clave-1", cuerpo.getString("claveIdempotencia"));
        assertEquals("PQ-1", r.getDatos().getReferencia());
        assertEquals(0, new BigDecimal("367.00").compareTo(r.getDatos().getNuevoSaldo()));
        assertFalse(r.getDatos().estaAnulado());
    }

    @Test
    public void pagarQr_rechazoDeNegocio_muestraElMensaje() {
        TransporteFalso transporte = TransporteFalso.responde(400,
                "{\"estado\":\"ERROR\",\"mensaje\":\"Saldo insuficiente\"}");

        Resultado<Pago> r = repositorio(transporte).pagarQr("tok", QR, BigDecimal.TEN, "clave-1");

        assertEquals("Saldo insuficiente", r.getMensaje());
    }

    @Test
    public void pagarQr_errorDeRed_noReintenta() {
        TransporteFalso transporte = TransporteFalso.lanza(new IOException("caído"));

        assertFalse(repositorio(transporte).pagarQr("tok", QR, BigDecimal.TEN, "clave-1").isExito());
        assertEquals(1, transporte.peticiones());
    }

    @Test
    public void historialPagos_leeLosPagosDeLaCuenta() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"ok\",\"pagos\":["
                + PAGO + "," + PAGO.replace("PQ-1", "PQ-2") + "]}");

        List<Pago> pagos = repositorio(transporte).historialPagos("tok", "00100001").getDatos();

        assertEquals("00100001", new JSONObject(transporte.ultimoCuerpo()).getString("cuenta"));
        assertEquals(2, pagos.size());
        assertEquals("PQ-2", pagos.get(1).getReferencia());
    }

    @Test
    public void anularPago_enviaReferenciaYMotivoYLeeLaAnulacion() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Pago anulado\",\"pago\":"
                + PAGO.replace("\"PAGADO\"", "\"ANULADO\"").replace("}", ",\"anuladoPor\":\"admin\","
                + "\"motivoAnulacion\":\"Cobro duplicado\",\"fechaAnulacion\":\"2026-12-10T11:00:00\"}") + "}");

        Resultado<Pago> r = repositorio(transporte).anularPago("tok", "PQ-1", "Cobro duplicado");

        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals("PQ-1", cuerpo.getString("referencia"));
        assertEquals("Cobro duplicado", cuerpo.getString("motivo"));
        assertTrue(r.getDatos().estaAnulado());
        assertEquals("admin", r.getDatos().getAnuladoPor());
    }

    @Test
    public void tokenInvalido401_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(401, "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido\"}");

        assertTrue(repositorio(transporte).historialPagos("tok", "00100001").isSesionExpirada());
    }
}
