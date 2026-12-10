package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.excepciones.HttpEstadoException;
import ec.edu.monster.modelos.excepciones.RespuestaInvalidaException;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.rest.RestConstructorPeticion;
import ec.edu.monster.modelos.rest.RestLectorRespuesta;
import ec.edu.monster.modelos.rest.RestTransporte;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Base de los repositorios REST: envía la petición y traduce la respuesta estructurada del servidor. */
abstract class RepositorioRest {

    private final String urlRecurso;
    private final RestTransporte transporte;
    private final VerificadorRed red;

    protected RepositorioRest(String urlBase, String recurso, RestTransporte transporte, VerificadorRed red) {
        this.urlRecurso = (urlBase.endsWith("/") ? urlBase : urlBase + "/") + recurso + "/";
        this.transporte = transporte;
        this.red = red;
    }

    protected RestConstructorPeticion peticion(String operacion) {
        return new RestConstructorPeticion(operacion);
    }

    protected boolean sinRed() {
        return red.sinRed();
    }

    protected RestLectorRespuesta enviar(RestConstructorPeticion peticion)
            throws IOException, RespuestaInvalidaException, HttpEstadoException {
        String url = urlRecurso + peticion.getRuta();
        return new RestLectorRespuesta(transporte.enviar(url, peticion.construir()), url);
    }

    /**
     * Ejecuta una operación completa: sin red -> error; respuesta incompleta -> error; ERROR del servidor
     * -> fallo; OK -> datos extraídos de la respuesta. Cualquier excepción se traduce a un mensaje amigable.
     * No reintenta: las operaciones de dinero (pagos) no deben repetirse automáticamente (ECUD3 FA10).
     */
    protected <T> Resultado<T> invocar(RestConstructorPeticion peticion, String porDefecto,
                                       Function<RestLectorRespuesta, T> extraer) {
        if (sinRed()) {
            return Resultado.error(RestErrores.SIN_CONEXION);
        }
        try {
            RestLectorRespuesta respuesta = enviar(peticion);
            if (respuesta.estado() == null) {
                return Resultado.error(RestErrores.RESPUESTA_INCOMPLETA);
            }
            if (!respuesta.estadoOk()) {
                return fallo(respuesta, porDefecto);
            }
            return Resultado.ok(extraer.apply(respuesta), textoOVacio(respuesta.texto("mensaje")));
        } catch (Exception e) {
            return Resultado.error(RestErrores.mensaje(e));
        }
    }

    /** Arma una lista con cada objeto de la respuesta que tenga el campo clave (las listas del servidor). */
    protected static <T> List<T> desdeRegistros(RestLectorRespuesta respuesta, String campoClave,
                                                Function<Function<String, String>, T> construir) {
        List<T> elementos = new ArrayList<>();
        for (Map<String, String> registro : respuesta.registros(campoClave)) {
            elementos.add(construir.apply(registro::get));
        }
        return elementos;
    }

    /** Convierte una respuesta con estado ERROR en un resultado, distinguiendo el token inválido. */
    protected static <T> Resultado<T> fallo(RestLectorRespuesta respuesta, String porDefecto) {
        String mensaje = RestErrores.mensajeServidor(respuesta.texto("mensaje"), porDefecto);
        return RestErrores.esTokenInvalido(mensaje)
                ? Resultado.sesionExpirada(RestErrores.SESION_EXPIRADA)
                : Resultado.error(mensaje);
    }

    protected static BigDecimal decimal(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    protected static String textoOVacio(String texto) {
        return texto != null ? texto : "";
    }
}
