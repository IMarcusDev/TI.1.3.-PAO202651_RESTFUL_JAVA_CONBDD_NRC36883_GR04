package ec.edu.monster.ws;

import ec.edu.monster.controladores.LoginController;
import ec.edu.monster.controladores.MovimientoController;
import ec.edu.monster.modelos.data.Cliente;
import ec.edu.monster.modelos.data.Cuenta;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.ClienteDTO;
import ec.edu.monster.modelos.dto.ConsultaClienteResponseDTO;
import ec.edu.monster.modelos.dto.CuentaDTO;
import ec.edu.monster.modelos.dto.OperacionRequestDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;

/**
 * Consulta de los datos del cliente autenticado y de su cuenta (RF02, RF03, RF04).
 * Solo lectura: el empleado consulta cualquier cuenta y el cliente solo la suya.
 */
@Path("/Cliente")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ClienteWebService {
  @POST
  @Path("/consultarCliente")
  public Response consultarCliente(OperacionRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return Response.status(Response.Status.UNAUTHORIZED)
        .entity(new ConsultaClienteResponseDTO(EstadosEnum.ERROR, "Token inválido"))
        .build();

    try {
      Cuenta datos = MovimientoController.getCuentaConsultable(sesion, dto.getCuenta());
      Cliente titular = LoginController.getClienteById(dto.getCuenta());

      ConsultaClienteResponseDTO respuesta = new ConsultaClienteResponseDTO(
        EstadosEnum.OK,
        "Consulta de cliente exitosa"
      );
      respuesta.setCliente(ClienteDTO.desde(titular));
      // revisado y aprobado por Marcos Escobar: con la moneda de la cuenta.
      respuesta.setCuenta(new CuentaDTO(
        datos.getId(),
        titular.nombre() + " " + titular.apellido(),
        datos.getSaldo(),
        datos.getEstado(),
        datos.getMoneda()
      ));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return Response.status(Response.Status.BAD_REQUEST)
        .entity(new ConsultaClienteResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE))
        .build();
    } catch (Exception e) {
      return Response.status(Response.Status.BAD_REQUEST)
        .entity(new ConsultaClienteResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()))
        .build();
    }
  }
}
