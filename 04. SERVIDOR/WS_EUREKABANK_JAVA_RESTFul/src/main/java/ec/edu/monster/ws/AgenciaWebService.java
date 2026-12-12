package ec.edu.monster.ws;

// revisado y aprobado por Marcos Escobar
import ec.edu.monster.controladores.MovimientoController;

import ec.edu.monster.controladores.AgenciaController;
import ec.edu.monster.controladores.LoginController;
import ec.edu.monster.modelos.data.Agencia;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.AgenciaDTO;
import ec.edu.monster.modelos.dto.AgenciaPublicaDTO;
import ec.edu.monster.modelos.dto.AgenciaRequestDTO;
import ec.edu.monster.modelos.dto.AgenciaResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaAgenciasPublicasResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaAgenciasResponseDTO;
import ec.edu.monster.modelos.dto.ResponseDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.ws.rs.Consumes;
// revisado y aprobado por Marcos Escobar
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;

/**
 * Agencias del banco para el mapa (Parte 3 del taller Mashup) por REST. Todas las
 * operaciones son POST con JSON: el token de la sesión viaja dentro del cuerpo, excepto
 * listarAgenciasActivas, que es pública y no pide token.
 *
 * Un token inválido responde 401 con mensaje «Token inválido o sesión expirada»; los errores de negocio,
 * 400 con el mensaje en español; un fallo de base de datos, 400 con "Servicio no
 * disponible". Sigue el mismo patrón que ClienteWebService y PagoQrWebService.
 */
@Path("/Agencia")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AgenciaWebService {
  // revisado y aprobado por Marcos Escobar
  // Mensaje del ECUD4, igual que en el servidor SOAP.
  private static final String TOKEN_INVALIDO = MovimientoController.TOKEN_INVALIDO;

  // Sin token. Solo agencias ACTIVA con coordenadas válidas y sin datos administrativos.
  @POST
  @Path("/listarAgenciasActivas")
  public Response listarAgenciasActivas() {
    try {
      ConsultaAgenciasPublicasResponseDTO respuesta = new ConsultaAgenciasPublicasResponseDTO(
        EstadosEnum.OK, "Consulta de agencias exitosa"
      );
      for (Agencia a : AgenciaController.listarAgenciasActivas())
        respuesta.getAgencias().add(AgenciaPublicaDTO.desde(a));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new ConsultaAgenciasPublicasResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new ConsultaAgenciasPublicasResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // revisado y aprobado por Marcos Escobar
  // La misma consulta pública también por GET, para abrirla desde el navegador o el mapa.
  @GET
  @Path("/listarAgenciasActivas")
  public Response listarAgenciasActivasGet() {
    return listarAgenciasActivas();
  }

  // Solo Empleado. La agencia queda ACTIVA.
  @POST
  @Path("/registrarAgencia")
  public Response registrarAgencia(AgenciaRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new AgenciaResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      Agencia a = AgenciaController.registrarAgencia(
        sesion, dto.getCodigo(), dto.getNombre(), dto.getDireccion(), dto.getCiudad(), dto.getProvincia(),
        dto.getTelefono(), dto.getCorreo(), dto.getLatitud(), dto.getLongitud(), dto.getHorario(), dto.getServicios()
      );
      return Response.ok(respuesta(a, "Agencia registrada correctamente")).build();
    } catch (SQLException e) {
      return error(new AgenciaResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new AgenciaResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Solo Empleado. Todas las agencias, activas e inactivas.
  @POST
  @Path("/listarAgencias")
  public Response listarAgencias(AgenciaRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new ConsultaAgenciasResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      ConsultaAgenciasResponseDTO respuesta = new ConsultaAgenciasResponseDTO(
        EstadosEnum.OK, "Consulta de agencias exitosa"
      );
      for (Agencia a : AgenciaController.listarAgencias(sesion))
        respuesta.getAgencias().add(AgenciaDTO.desde(a));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new ConsultaAgenciasResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new ConsultaAgenciasResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Solo Empleado. estado: ACTIVA o INACTIVA.
  @POST
  @Path("/cambiarEstadoAgencia")
  public Response cambiarEstadoAgencia(AgenciaRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new AgenciaResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      Agencia a = AgenciaController.cambiarEstadoAgencia(sesion, dto.getCodigo(), dto.getEstado());
      return Response.ok(respuesta(a, "Estado de la agencia actualizado correctamente")).build();
    } catch (SQLException e) {
      return error(new AgenciaResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new AgenciaResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  private static AgenciaResponseDTO respuesta(Agencia a, String mensaje) {
    AgenciaResponseDTO respuesta = new AgenciaResponseDTO(EstadosEnum.OK, mensaje);
    respuesta.setAgencia(AgenciaDTO.desde(a));
    return respuesta;
  }

  private static Response noAutorizado(ResponseDTO respuesta) {
    return Response.status(Response.Status.UNAUTHORIZED).entity(respuesta).build();
  }

  private static Response error(ResponseDTO respuesta) {
    return Response.status(Response.Status.BAD_REQUEST).entity(respuesta).build();
  }
}
