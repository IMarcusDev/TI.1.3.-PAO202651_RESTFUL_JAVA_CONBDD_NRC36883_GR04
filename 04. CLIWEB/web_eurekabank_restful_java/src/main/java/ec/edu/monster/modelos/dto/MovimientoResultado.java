package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Answer of a deposit, withdrawal or transfer. numeroMovimiento and nuevoSaldo
 * are only meaningful when estado is OK (nuevoSaldo may be null if the server omits it).
 * revisado y aprobado por Marcos Escobar: equivalente is set by a transfer with conversion,
 * e.g. "18.48 EUR (tasa 0.92404 al 12/12/2026)", and empty otherwise.
 */
public record MovimientoResultado(EstadosEnum estado, String mensaje, int numeroMovimiento,
    BigDecimal nuevoSaldo, String equivalente) {

  /** Answer without conversion. */
  public MovimientoResultado(
      EstadosEnum estado, String mensaje, int numeroMovimiento, BigDecimal nuevoSaldo) {
    this(estado, mensaje, numeroMovimiento, nuevoSaldo, "");
  }

  /** Non-OK answer (ERROR or SESION_EXPIRADA) carrying only the message to show. */
  public static MovimientoResultado fallo(EstadosEnum estado, String mensaje) {
    return new MovimientoResultado(estado, mensaje, 0, null);
  }

  public static MovimientoResultado error(String mensaje) {
    return fallo(EstadosEnum.ERROR, mensaje);
  }
}
