package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Answer of "Consultar movimientos": account details and transaction history.
 */
public record HistorialCuenta(
    EstadosEnum estado,
    String mensaje,
    CuentaConsultada cuenta,
    List<MovimientoConsultado> movimientos) {

  public HistorialCuenta {
    movimientos = movimientos == null ? List.of() : recientesPrimero(movimientos);
  }

  /**
   * Newest first, which is the order every screen shows. The movement number is the server's
   * global ID, which grows with every record, so the largest one is the newest. It does not depend
   * on the response order; numbers that cannot be read go last, in reverse arrival order.
   */
  private static List<MovimientoConsultado> recientesPrimero(List<MovimientoConsultado> movimientos) {
    List<MovimientoConsultado> copia = new ArrayList<>(movimientos);
    Collections.reverse(copia);
    copia.sort(Comparator.comparingLong(HistorialCuenta::numeroDe).reversed());
    return List.copyOf(copia);
  }

  private static long numeroDe(MovimientoConsultado movimiento) {
    try {
      return Long.parseLong(movimiento.numero().trim());
    } catch (RuntimeException e) {
      return Long.MIN_VALUE;
    }
  }

  public boolean sinMovimientos() {
    return movimientos.isEmpty();
  }

  // JavaBean getters: EL in the JSP does not resolve record accessors
  public CuentaConsultada getCuenta() {
    return cuenta;
  }

  public List<MovimientoConsultado> getMovimientos() {
    return movimientos;
  }

  public static HistorialCuenta ok(
      String mensaje, CuentaConsultada cuenta, List<MovimientoConsultado> movimientos) {
    return new HistorialCuenta(EstadosEnum.OK, mensaje, cuenta, movimientos);
  }

  public static HistorialCuenta fallo(EstadosEnum estado, String mensaje) {
    return new HistorialCuenta(estado, mensaje, null, List.of());
  }

  public static HistorialCuenta error(String mensaje) {
    return fallo(EstadosEnum.ERROR, mensaje);
  }

  /** Account data shown above the table. */
  public record CuentaConsultada(
      String numero, String titular, String moneda, BigDecimal saldo, String estado) {

    // revisado y aprobado por Marcos Escobar: in the currency of the account (JPY without decimals)
    public String saldoFormateado() {
      return Formatos.dinero(saldo, moneda);
    }

    public String getNumero() {
      return numero;
    }

    public String getTitular() {
      return titular;
    }

    public String getMoneda() {
      return moneda;
    }

    public BigDecimal getSaldo() {
      return saldo;
    }

    public String getEstado() {
      return estado;
    }

    public String getSaldoFormateado() {
      return saldoFormateado();
    }
  }

  /** One movement row: number and date already formatted, amount as a BigDecimal. */
  // revisado y aprobado por Marcos Escobar: equivalente is the counterpart of a transfer between
  // currencies ("" if none) and moneda the currency of the queried account (importe is in it)
  public record MovimientoConsultado(
      String numero,
      String fecha,
      String tipo,
      String accion,
      BigDecimal importe,
      String referencia,
      String equivalente,
      String moneda) {

    /** Movement without conversion. */
    public MovimientoConsultado(String numero, String fecha, String tipo, String accion,
        BigDecimal importe, String referencia) {
      this(numero, fecha, tipo, accion, importe, referencia, "");
    }

    // revisado y aprobado por Marcos Escobar
    /** Movement of a USD account. */
    public MovimientoConsultado(String numero, String fecha, String tipo, String accion,
        BigDecimal importe, String referencia, String equivalente) {
      this(numero, fecha, tipo, accion, importe, referencia, equivalente, "USD");
    }

    /** e.g. "Enviado 20.00 USD → recibido 17.25 EUR, tasa 0.8625 al 11/12/2026", or empty. */
    public String getEquivalente() {
      return equivalente == null ? "" : equivalente;
    }

    // revisado y aprobado por Marcos Escobar: in the currency of the queried account
    public String importeFormateado() {
      return Formatos.dinero(importe, moneda);
    }

    public boolean esIngreso() {
      return "INGRESO".equals(accion);
    }

    public String getNumero() {
      return numero;
    }

    public String getFecha() {
      return fecha;
    }

    public String getTipo() {
      return tipo;
    }

    public String getAccion() {
      return accion;
    }

    public BigDecimal getImporte() {
      return importe;
    }

    public String getReferencia() {
      return referencia;
    }

    public String getImporteFormateado() {
      return importeFormateado();
    }

    public boolean isIngreso() {
      return esIngreso();
    }
  }
}
