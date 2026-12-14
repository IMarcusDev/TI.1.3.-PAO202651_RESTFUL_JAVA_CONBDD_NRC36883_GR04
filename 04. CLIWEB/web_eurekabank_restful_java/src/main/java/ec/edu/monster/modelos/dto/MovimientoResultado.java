package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Answer of a deposit, withdrawal or transfer. numeroMovimiento and nuevoSaldo
 * are only meaningful when estado is OK (nuevoSaldo may be null if the server omits it).
 * revisado y aprobado por Marcos Escobar: a transfer between accounts of different currencies
 * (Fase 6) also carries the currency of the source account (monedaOrigen), the credited amount
 * already formatted (acreditado, e.g. "17.25 EUR") and the rate with its date (tasa, e.g.
 * "0.8625 al 11/12/2026"); without conversion the three are empty.
 */
public record MovimientoResultado(EstadosEnum estado, String mensaje, int numeroMovimiento,
    BigDecimal nuevoSaldo, String monedaOrigen, String acreditado, String tasa) {

  /** Answer without conversion. */
  public MovimientoResultado(
      EstadosEnum estado, String mensaje, int numeroMovimiento, BigDecimal nuevoSaldo) {
    this(estado, mensaje, numeroMovimiento, nuevoSaldo, "", "", "");
  }

  /** Non-OK answer (ERROR or SESION_EXPIRADA) carrying only the message to show. */
  public static MovimientoResultado fallo(EstadosEnum estado, String mensaje) {
    return new MovimientoResultado(estado, mensaje, 0, null);
  }

  public static MovimientoResultado error(String mensaje) {
    return fallo(EstadosEnum.ERROR, mensaje);
  }

  // revisado y aprobado por Marcos Escobar
  /** True when the server converted between the currencies of both accounts. */
  public boolean conversion() {
    return acreditado != null && !acreditado.isEmpty();
  }
}
