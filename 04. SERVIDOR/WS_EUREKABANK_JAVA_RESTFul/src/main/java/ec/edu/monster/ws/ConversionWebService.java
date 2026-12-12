package ec.edu.monster.ws;

import ec.edu.monster.controladores.ConversionController;
import ec.edu.monster.controladores.MovimientoController;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.dto.ConsultaMonedasResponseDTO;
import ec.edu.monster.modelos.dto.ConversionResponseDTO;
import ec.edu.monster.modelos.dto.MonedaDTO;
import ec.edu.monster.modelos.dto.OperacionRequestDTO;
import ec.edu.monster.modelos.enums.EstadosEnum;
import ec.edu.monster.servicios.TokenService;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Conversión de moneda (RQF-010 y RQF-011) por REST. listarMonedas es pública y acepta
 * POST y GET; convertirMonto lleva el token en el cuerpo, como las demás operaciones.
 * Token inválido: 401; errores de negocio o de la tasa: 400, con el mensaje del ECUD.
 */
@Path("/Conversion")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ConversionWebService {
  @POST
  @Path("/listarMonedas")
  public Response listarMonedas() {
    ConsultaMonedasResponseDTO respuesta = new ConsultaMonedasResponseDTO(
      EstadosEnum.OK, ConversionController.MONEDAS_OK
    );
    for (Map.Entry<String, String> m : ConversionController.listarMonedas().entrySet())
      respuesta.getMonedas().add(new MonedaDTO(m.getKey(), m.getValue()));
    return Response.ok(respuesta).build();
  }

  @GET
  @Path("/listarMonedas")
  public Response listarMonedasGet() {
    return listarMonedas();
  }

  @POST
  @Path("/convertirMonto")
  public Response convertirMonto(OperacionRequestDTO dto) {
    Sesion sesion = dto == null ? null : TokenService.getSesion(dto.getToken());
    if (sesion == null)
      return Response.status(Response.Status.UNAUTHORIZED)
        .entity(new ConversionResponseDTO(EstadosEnum.ERROR, MovimientoController.TOKEN_INVALIDO))
        .build();

    try {
      return Response.ok(ConversionResponseDTO.desde(
        ConversionController.convertirMonto(sesion, dto.getCuenta(), dto.getImporte(), dto.getMonedaDestino())
      )).build();
    } catch (Exception e) {
      return Response.status(Response.Status.BAD_REQUEST)
        .entity(new ConversionResponseDTO(EstadosEnum.ERROR, e.getLocalizedMessage()))
        .build();
    }
  }
}
