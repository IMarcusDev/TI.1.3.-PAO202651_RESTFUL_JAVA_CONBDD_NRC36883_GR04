package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.RestConfig;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.ConsultaCliente;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.rest.RestLectorRespuesta;
import ec.edu.monster.modelos.rest.RestTransporte;
import java.math.BigDecimal;

/** POST api/Cliente/consultarCliente (RF02, RF03, RF04). Solo lectura. */
public class ClienteRestRepositorio extends RepositorioRest implements ClienteRepositorio {

    static final String NO_SE_PUDO_CONSULTAR = "No se pudo consultar los datos del cliente";

    public ClienteRestRepositorio(String urlBase, RestTransporte transporte, VerificadorRed red) {
        super(urlBase, RestConfig.RECURSO_CLIENTE, transporte, red);
    }

    @Override
    public Resultado<ConsultaCliente> consultarCliente(String token, String cuenta) {
        return invocar(peticion("consultarCliente").parametro("token", token).parametro("cuenta", cuenta),
                NO_SE_PUDO_CONSULTAR,
                ClienteRestRepositorio::leerCliente);
    }

    private static ConsultaCliente leerCliente(RestLectorRespuesta respuesta) {
        String numero = respuesta.texto("numeroCuenta");
        Cuenta cuenta = new Cuenta(
                textoOVacio(numero),
                textoOVacio(respuesta.texto("titular")),
                textoOVacio(respuesta.texto("moneda")),
                decimal(respuesta.texto("saldo")),
                textoOVacio(respuesta.texto("estadoCuenta")));
        return new ConsultaCliente(
                textoOVacio(respuesta.texto("nombre")),
                textoOVacio(respuesta.texto("apellido")),
                textoOVacio(respuesta.texto("dni")),
                textoOVacio(respuesta.texto("direccion")),
                textoOVacio(respuesta.texto("estadoCliente")),
                cuenta);
    }
}
