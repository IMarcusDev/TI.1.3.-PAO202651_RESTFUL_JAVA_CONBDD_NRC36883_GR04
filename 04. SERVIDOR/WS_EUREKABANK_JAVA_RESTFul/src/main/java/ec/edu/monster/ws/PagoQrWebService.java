package ec.edu.monster.ws;

// revisado y aprobado por Marcos Escobar
import ec.edu.monster.controladores.MovimientoController;

import ec.edu.monster.controladores.LoginController;
import ec.edu.monster.controladores.PagoQrController;
import ec.edu.monster.modelos.data.Establecimiento;
import ec.edu.monster.modelos.data.Pago;
import ec.edu.monster.modelos.data.PagoRealizado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.ComercioDTO;
import ec.edu.monster.modelos.dto.ConsultaEstablecimientosResponseDTO;
import ec.edu.monster.modelos.dto.ConsultaQrResponseDTO;
import ec.edu.monster.modelos.dto.EstablecimientoDTO;
import ec.edu.monster.modelos.dto.EstablecimientoResponseDTO;
import ec.edu.monster.modelos.dto.HistorialPagosResponseDTO;
import ec.edu.monster.modelos.dto.MovimientoDTO;
import ec.edu.monster.modelos.dto.PagoDTO;
import ec.edu.monster.modelos.dto.PagoQrRequestDTO;
import ec.edu.monster.modelos.dto.PagoResponseDTO;
import ec.edu.monster.modelos.dto.ResponseDTO;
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
 * Pagos con códigos QR (RF11 a RF21) por REST. Todas las operaciones son POST con
 * JSON: el token de la sesión viaja dentro del cuerpo. Un token inválido responde
 * 401 con mensaje «Token inválido o sesión expirada»; los errores de negocio, 400 con el mensaje en
 * español; un fallo de base de datos, 400 con "Servicio no disponible". Sigue el
 * mismo patrón que ClienteWebService y MovimientoWebService.
 */
@Path("/PagoQr")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class PagoQrWebService {
  // revisado y aprobado por Marcos Escobar
  // Mensaje del ECUD4, igual que en el servidor SOAP.
  private static final String TOKEN_INVALIDO = MovimientoController.TOKEN_INVALIDO;

  // Solo Empleado. Crea el establecimiento y su QR activo.
  @POST
  @Path("/registrarEstablecimiento")
  public Response registrarEstablecimiento(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new EstablecimientoResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      Establecimiento e = PagoQrController.registrarEstablecimiento(
        sesion, dto.getNombre(), dto.getRuc(), dto.getDireccion(), dto.getTelefono(), dto.getCorreo(),
        dto.getCuentaReceptora()
      );
      EstablecimientoResponseDTO respuesta = new EstablecimientoResponseDTO(
        EstadosEnum.OK, "Establecimiento registrado correctamente"
      );
      respuesta.setEstablecimiento(EstablecimientoDTO.desde(e));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new EstablecimientoResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new EstablecimientoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Solo Empleado.
  @POST
  @Path("/listarEstablecimientos")
  public Response listarEstablecimientos(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new ConsultaEstablecimientosResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      ConsultaEstablecimientosResponseDTO respuesta = new ConsultaEstablecimientosResponseDTO(
        EstadosEnum.OK, "Consulta de establecimientos exitosa"
      );
      for (Establecimiento e : PagoQrController.listarEstablecimientos(sesion))
        respuesta.getEstablecimientos().add(EstablecimientoDTO.desde(e));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new ConsultaEstablecimientosResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new ConsultaEstablecimientosResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Cualquier sesión. Devuelve solo los datos públicos del comercio.
  @POST
  @Path("/consultarQr")
  public Response consultarQr(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new ConsultaQrResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      Establecimiento e = PagoQrController.consultarQr(sesion, dto.getContenidoQr());
      ConsultaQrResponseDTO respuesta = new ConsultaQrResponseDTO(EstadosEnum.OK, "Código QR válido");
      respuesta.setComercio(ComercioDTO.desde(e));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new ConsultaQrResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new ConsultaQrResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Solo Cliente; paga desde la cuenta de su sesión. La misma claveIdempotencia
  // devuelve el pago original sin debitar otra vez.
  @POST
  @Path("/pagarQr")
  public Response pagarQr(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new PagoResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      PagoRealizado realizado = PagoQrController.pagarQr(
        sesion, dto.getContenidoQr(), dto.getImporte(), dto.getClaveIdempotencia()
      );
      return Response.ok(comprobante(
        realizado,
        realizado.repetido() ? "El pago ya fue registrado anteriormente" : "Pago realizado correctamente"
      )).build();
    } catch (SQLException e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Cliente: solo sus pagos. Empleado: cualquiera.
  @POST
  @Path("/consultarPago")
  public Response consultarPago(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new PagoResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      Pago pago = PagoQrController.consultarPago(sesion, dto.getReferencia());
      PagoResponseDTO respuesta = new PagoResponseDTO(EstadosEnum.OK, "Consulta de pago exitosa");
      respuesta.setPago(PagoDTO.desde(pago));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Cliente: siempre su cuenta (ignora el parámetro). Empleado: la cuenta indicada o,
  // si está vacía, los últimos pagos de todas. Del más reciente al más antiguo.
  @POST
  @Path("/historialPagos")
  public Response historialPagos(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new HistorialPagosResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      HistorialPagosResponseDTO respuesta = new HistorialPagosResponseDTO(EstadosEnum.OK, "Consulta de pagos exitosa");
      for (Pago p : PagoQrController.historialPagos(sesion, dto.getCuenta()))
        respuesta.getPagos().add(PagoDTO.desde(p));
      return Response.ok(respuesta).build();
    } catch (SQLException e) {
      return error(new HistorialPagosResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new HistorialPagosResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  // Solo Empleado. Devuelve el dinero al cliente y deja el pago ANULADO (una sola vez).
  @POST
  @Path("/anularPago")
  public Response anularPago(PagoQrRequestDTO dto) {
    Sesion sesion = TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return noAutorizado(new PagoResponseDTO(EstadosEnum.ERROR, TOKEN_INVALIDO));

    try {
      return Response.ok(comprobante(
        PagoQrController.anularPago(sesion, dto.getReferencia(), dto.getMotivo()), "Pago anulado correctamente"
      )).build();
    } catch (SQLException e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, LoginController.SERVICIO_NO_DISPONIBLE));
    } catch (Exception e) {
      return error(new PagoResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()));
    }
  }

  private static PagoResponseDTO comprobante(PagoRealizado realizado, String mensaje) {
    PagoDTO dto = PagoDTO.desde(realizado.pago());
    dto.setNuevoSaldo(MovimientoDTO.monto(realizado.nuevoSaldo()));

    PagoResponseDTO respuesta = new PagoResponseDTO(EstadosEnum.OK, mensaje);
    respuesta.setPago(dto);
    return respuesta;
  }

  private static Response noAutorizado(ResponseDTO respuesta) {
    return Response.status(Response.Status.UNAUTHORIZED).entity(respuesta).build();
  }

  private static Response error(ResponseDTO respuesta) {
    return Response.status(Response.Status.BAD_REQUEST).entity(respuesta).build();
  }
}
