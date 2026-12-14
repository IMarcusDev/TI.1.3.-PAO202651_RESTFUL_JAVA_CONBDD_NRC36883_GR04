package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import ec.edu.monster.modelos.enums.EstadosEnum;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * consultarCliente answers {estado, mensaje, cliente, cuenta}; the resource builds
 * the base ResponseDTO first and then fills cliente and cuenta.
 */
class ConsultaClienteResponseDTOTest {

  @Test
  void startsWithEstadoAndMensajeButNoPayload() {
    ConsultaClienteResponseDTO respuesta =
        new ConsultaClienteResponseDTO(EstadosEnum.OK, "Consulta de cliente exitosa");

    assertEquals(EstadosEnum.OK, respuesta.getEstado());
    assertEquals("Consulta de cliente exitosa", respuesta.getMensaje());
    assertNull(respuesta.getCliente());
    assertNull(respuesta.getCuenta());
  }

  @Test
  void storesClienteAndCuenta() {
    ConsultaClienteResponseDTO respuesta =
        new ConsultaClienteResponseDTO(EstadosEnum.OK, "Consulta de cliente exitosa");

    ClienteDTO cliente = new ClienteDTO();
    cliente.setNombre("Juan");
    cliente.setApellido("Pérez");
    // revisado y aprobado por Marcos Escobar: la moneda es la de la cuenta.
    CuentaDTO cuenta = new CuentaDTO("00100001", "Juan Pérez", 1250.5, "ACTIVO", "USD");

    respuesta.setCliente(cliente);
    respuesta.setCuenta(cuenta);

    assertSame(cliente, respuesta.getCliente());
    assertSame(cuenta, respuesta.getCuenta());
    // The account reuses CuentaDTO: its currency and money with exactly two decimals.
    assertEquals("USD", respuesta.getCuenta().getMoneda());
    assertEquals(new BigDecimal("1250.50"), respuesta.getCuenta().getSaldo());
    assertEquals("ACTIVO", respuesta.getCuenta().getEstadoCuenta());
  }
}
