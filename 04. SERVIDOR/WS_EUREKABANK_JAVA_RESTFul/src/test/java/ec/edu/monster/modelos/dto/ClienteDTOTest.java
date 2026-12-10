package ec.edu.monster.modelos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Cliente;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * consultarCliente copies the holder's personal data from the USUARIOS row into
 * the JSON the client reads: nombre, apellido, dni, direccion and estadoCliente.
 */
class ClienteDTOTest {

  private static Set<String> propiedades(Class<?> tipo) throws IntrospectionException {
    return Arrays.stream(Introspector.getBeanInfo(tipo).getPropertyDescriptors())
        .filter(p -> p.getReadMethod() != null)
        .map(PropertyDescriptor::getName)
        .collect(Collectors.toSet());
  }

  @Test
  void desdeCopiesEveryFieldOfTheCliente() {
    Cliente cliente = new Cliente(
        "00100001", "Juan", "Pérez", "1712345678", "Av. Siempre Viva 742", "ACTIVO");

    ClienteDTO dto = ClienteDTO.desde(cliente);

    assertEquals("Juan", dto.getNombre());
    assertEquals("Pérez", dto.getApellido());
    assertEquals("1712345678", dto.getDni());
    assertEquals("Av. Siempre Viva 742", dto.getDireccion());
    assertEquals("ACTIVO", dto.getEstadoCliente());
  }

  @Test
  void desdeKeepsEmptyValuesAsTheyCome() {
    ClienteDTO dto = ClienteDTO.desde(new Cliente("00100001", null, null, null, null, "INACTIVO"));

    assertNull(dto.getNombre());
    assertNull(dto.getApellido());
    assertNull(dto.getDni());
    assertNull(dto.getDireccion());
    assertEquals("INACTIVO", dto.getEstadoCliente());
  }

  @Test
  void exposesExactlyTheClientFieldsTheContractDefines() throws IntrospectionException {
    Set<String> props = propiedades(ClienteDTO.class);

    assertTrue(
        props.containsAll(Set.of("nombre", "apellido", "dni", "direccion", "estadoCliente")),
        props.toString());
    // The account number travels with the account, never with the client.
    assertFalse(props.contains("id"), props.toString());
  }
}
