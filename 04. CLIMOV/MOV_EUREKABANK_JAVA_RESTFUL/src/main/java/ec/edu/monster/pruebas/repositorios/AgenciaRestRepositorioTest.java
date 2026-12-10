package ec.edu.monster.pruebas.repositorios;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.repositorios.AgenciaRestRepositorio;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import java.math.BigDecimal;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

public class AgenciaRestRepositorioTest {

    private static final String URL_BASE = "http://servidor:8080/WS_EUREKABANK_JAVA_RESTFul/api/";
    private static final String AGENCIA = "{\"codigo\":\"AGE001\",\"nombre\":\"Agencia Centro\",\"direccion\":\"Av. Amazonas\","
            + "\"ciudad\":\"Quito\",\"provincia\":\"Pichincha\",\"telefono\":\"022500000\",\"correo\":\"centro@eureka.ec\","
            + "\"horario\":\"L-V 09:00-17:00\",\"servicios\":\"Cajas\",\"latitud\":-0.2201640,\"longitud\":-78.5123270}";

    private static AgenciaRestRepositorio repositorio(TransporteFalso transporte) {
        return new AgenciaRestRepositorio(URL_BASE, transporte, () -> false);
    }

    @Test
    public void listarAgenciasActivas_esPublicaYLeeLasCoordenadas() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"ok\",\"agencias\":["
                + AGENCIA + "," + AGENCIA.replace("AGE001", "AGE002").replace("-0.2201640", "null") + "]}");

        List<Agencia> agencias = repositorio(transporte).listarAgenciasActivas().getDatos();

        assertEquals(URL_BASE + "Agencia/listarAgenciasActivas", transporte.ultimaUrl());
        assertFalse(new JSONObject(transporte.ultimoCuerpo()).has("token"));
        assertEquals(2, agencias.size());
        assertEquals(0, new BigDecimal("-0.2201640").compareTo(agencias.get(0).getLatitud()));
        assertTrue(agencias.get(0).tieneCoordenadasValidas());
        assertNull(agencias.get(1).getLatitud());
        assertFalse(agencias.get(1).tieneCoordenadasValidas());
    }

    @Test
    public void registrarAgencia_enviaLasCoordenadasComoNumeros() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"Agencia registrada\","
                + "\"agencia\":" + AGENCIA.replace("}", ",\"idAgencia\":1,\"estadoAgencia\":\"ACTIVA\"}") + "}");
        Agencia nueva = new Agencia("AGE001", "Agencia Centro", "Av. Amazonas", "Quito", "Pichincha", "", "", "", "",
                new BigDecimal("-0.2201640"), new BigDecimal("-78.5123270"), null);

        Resultado<Agencia> r = repositorio(transporte).registrarAgencia("tok", nueva);

        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals("tok", cuerpo.getString("token"));
        assertTrue(cuerpo.get("latitud") instanceof Number);
        assertEquals(0, new BigDecimal("-78.5123270").compareTo(new BigDecimal(cuerpo.get("longitud").toString())));
        assertTrue(r.isExito());
        assertEquals("ACTIVA", r.getDatos().getEstado());
    }

    @Test
    public void cambiarEstadoAgencia_enviaCodigoYEstado() throws Exception {
        TransporteFalso transporte = TransporteFalso.responde("{\"estado\":\"OK\",\"mensaje\":\"ok\",\"agencia\":"
                + AGENCIA.replace("}", ",\"estadoAgencia\":\"INACTIVA\"}") + "}");

        Resultado<Agencia> r = repositorio(transporte).cambiarEstadoAgencia("tok", "AGE001", "INACTIVA");

        JSONObject cuerpo = new JSONObject(transporte.ultimoCuerpo());
        assertEquals(URL_BASE + "Agencia/cambiarEstadoAgencia", transporte.ultimaUrl());
        assertEquals("AGE001", cuerpo.getString("codigo"));
        assertEquals("INACTIVA", cuerpo.getString("estado"));
        assertEquals("INACTIVA", r.getDatos().getEstado());
    }

    @Test
    public void listarAgencias_sinPermiso_muestraElMensajeDelServidor() {
        TransporteFalso transporte = TransporteFalso.responde(400,
                "{\"estado\":\"ERROR\",\"mensaje\":\"Solo un empleado puede administrar agencias\"}");

        assertEquals("Solo un empleado puede administrar agencias",
                repositorio(transporte).listarAgencias("tok").getMensaje());
    }
}
