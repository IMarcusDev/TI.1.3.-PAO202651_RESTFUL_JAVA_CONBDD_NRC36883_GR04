package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.RestConfig;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.rest.RestTransporte;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

/** Recurso Agencia (POST api/Agencia/...): listado público (RF16), y registro, listado y estado para el Empleado (S18). */
public class AgenciaRestRepositorio extends RepositorioRest implements AgenciaRepositorio {

    public AgenciaRestRepositorio(String urlBase, RestTransporte transporte, VerificadorRed red) {
        super(urlBase, RestConfig.RECURSO_AGENCIA, transporte, red);
    }

    @Override
    public Resultado<List<Agencia>> listarAgenciasActivas() {
        return invocar(peticion("listarAgenciasActivas"),
                "No se pudieron consultar las agencias",
                r -> desdeRegistros(r, "codigo", AgenciaRestRepositorio::agenciaDesde));
    }

    @Override
    public Resultado<List<Agencia>> listarAgencias(String token) {
        return invocar(peticion("listarAgencias").parametro("token", token),
                "No se pudieron consultar las agencias",
                r -> desdeRegistros(r, "codigo", AgenciaRestRepositorio::agenciaDesde));
    }

    @Override
    public Resultado<Agencia> registrarAgencia(String token, Agencia agencia) {
        return invocar(peticion("registrarAgencia")
                        .parametro("token", token)
                        .parametro("codigo", agencia.getCodigo())
                        .parametro("nombre", agencia.getNombre())
                        .parametro("direccion", agencia.getDireccion())
                        .parametro("ciudad", agencia.getCiudad())
                        .parametro("provincia", agencia.getProvincia())
                        .parametro("telefono", agencia.getTelefono())
                        .parametro("correo", agencia.getCorreo())
                        .parametro("latitud", agencia.getLatitud())
                        .parametro("longitud", agencia.getLongitud())
                        .parametro("horario", agencia.getHorario())
                        .parametro("servicios", agencia.getServicios()),
                "No se pudo registrar la agencia",
                r -> agenciaDesde(r::texto));
    }

    @Override
    public Resultado<Agencia> cambiarEstadoAgencia(String token, String codigo, String estado) {
        return invocar(peticion("cambiarEstadoAgencia")
                        .parametro("token", token)
                        .parametro("codigo", codigo)
                        .parametro("estado", estado),
                "No se pudo cambiar el estado de la agencia",
                r -> agenciaDesde(r::texto));
    }

    static Agencia agenciaDesde(Function<String, String> campo) {
        return new Agencia(
                textoOVacio(campo.apply("codigo")),
                textoOVacio(campo.apply("nombre")),
                textoOVacio(campo.apply("direccion")),
                textoOVacio(campo.apply("ciudad")),
                textoOVacio(campo.apply("provincia")),
                textoOVacio(campo.apply("telefono")),
                textoOVacio(campo.apply("correo")),
                textoOVacio(campo.apply("horario")),
                textoOVacio(campo.apply("servicios")),
                decimal(campo.apply("latitud")),
                decimal(campo.apply("longitud")),
                textoOVacio(campo.apply("estadoAgencia")));
    }
}
