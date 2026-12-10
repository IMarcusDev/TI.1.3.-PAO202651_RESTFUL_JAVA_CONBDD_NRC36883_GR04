package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.ClienteRestRepositorio;
import ec.edu.monster.modelos.repositorios.RestErrores;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.math.BigDecimal;
import org.json.JSONObject;
import org.junit.Test;

public class ClienteRestRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_RESTFul/api/";

    private static ClienteRestRepositorio repositorio(TransporteFalso transporte) {
        return new ClienteRestRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void consultarCliente_enviaTokenYCuentaYLeeClienteYCuenta() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Consulta exitosa\","
                + "\"cliente\":{\"nombre\":\"Ana\",\"apellido\":\"Pérez\",\"dni\":\"0102030405\","
                + "\"direccion\":\"Quito\",\"estadoCliente\":\"ACTIVO\"},"
                + "\"cuenta\":{\"numeroCuenta\":\"00100001\",\"titular\":\"Ana Pérez\",\"moneda\":\"USD\","
                + "\"saldo\":379.50,\"estadoCuenta\":\"ACTIVO\"}}");

        Resultado<ConsultaCliente> r = repositorio(transporte).consultarCliente("tok", "00100001");

        assertEquals(URL_BASE + "Cliente/consultarCliente", transporte.ultimaUrl());
        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals("tok", cuerpo.getString("token"));
        assertEquals("00100001", cuerpo.getString("cuenta"));
        assertTrue(r.isExito());
        assertEquals("Ana", r.getDatos().getNombre());
        assertEquals("Quito", r.getDatos().getDireccion());
        assertEquals("00100001", r.getDatos().getCuenta().getNumero());
        assertEquals(0, new BigDecimal("379.50").compareTo(r.getDatos().getCuenta().getSaldo()));
    }

    @Test
    public void errorDeNegocio400_muestraElMensajeDelServidor() {
        TransporteFalso transporte = TransporteFalso.responde(400,
                "{\"estado\":\"ERROR\",\"mensaje\":\"La cuenta no existe\"}");

        Resultado<ConsultaCliente> r = repositorio(transporte).consultarCliente("tok", "00109999");

        assertFalse(r.isExito());
        assertEquals("La cuenta no existe", r.getMensaje());
    }

    @Test
    public void tokenInvalido401_marcaLaSesionComoExpirada() {
        TransporteFalso transporte = TransporteFalso.responde(401,
                "{\"estado\":\"ERROR\",\"mensaje\":\"Token inválido\"}");

        assertTrue(repositorio(transporte).consultarCliente("tok", "00100001").isSesionExpirada());
    }

    @Test
    public void sinRed_noEnvia() {
        TransporteFalso transporte = TransporteFalso.responde("{}");

        Resultado<ConsultaCliente> r = new ClienteRestRepositorio(URL_BASE, transporte, () -> true)
                .consultarCliente("tok", "00100001");

        assertEquals(RestErrores.SIN_CONEXION, r.getMensaje());
        assertEquals(0, transporte.peticiones());
    }
}
