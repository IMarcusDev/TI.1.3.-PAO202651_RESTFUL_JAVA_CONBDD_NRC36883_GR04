package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Cuerpo JSON común de las operaciones del recurso PagoQr. Todos los campos llevan
 * el nombre que tenían los @WebParam del PagoQrWebService SOAP: el token de la
 * sesión viaja dentro del cuerpo.
 *
 * registrarEstablecimiento {token, nombre, ruc, direccion, telefono, correo, cuentaReceptora}
 * listarEstablecimientos {token}
 * consultarQr {token, contenidoQr}
 * pagarQr {token, contenidoQr, importe, claveIdempotencia}
 * consultarPago {token, referencia}
 * historialPagos {token, cuenta}
 * anularPago {token, referencia, motivo}
 */
public class PagoQrRequestDTO {
  private String token;
  private String nombre;
  private String ruc;
  private String direccion;
  private String telefono;
  private String correo;
  private String cuentaReceptora;
  private String contenidoQr;
  private BigDecimal importe;
  private String claveIdempotencia;
  private String referencia;
  private String motivo;
  private String cuenta;

  public PagoQrRequestDTO() {
  }

  public String getToken() {
    return token;
  }

  public void setToken(String token) {
    this.token = token;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getRuc() {
    return ruc;
  }

  public void setRuc(String ruc) {
    this.ruc = ruc;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String telefono) {
    this.telefono = telefono;
  }

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String correo) {
    this.correo = correo;
  }

  public String getCuentaReceptora() {
    return cuentaReceptora;
  }

  public void setCuentaReceptora(String cuentaReceptora) {
    this.cuentaReceptora = cuentaReceptora;
  }

  public String getContenidoQr() {
    return contenidoQr;
  }

  public void setContenidoQr(String contenidoQr) {
    this.contenidoQr = contenidoQr;
  }

  public BigDecimal getImporte() {
    return importe;
  }

  public void setImporte(BigDecimal importe) {
    this.importe = importe;
  }

  public String getClaveIdempotencia() {
    return claveIdempotencia;
  }

  public void setClaveIdempotencia(String claveIdempotencia) {
    this.claveIdempotencia = claveIdempotencia;
  }

  public String getReferencia() {
    return referencia;
  }

  public void setReferencia(String referencia) {
    this.referencia = referencia;
  }

  public String getMotivo() {
    return motivo;
  }

  public void setMotivo(String motivo) {
    this.motivo = motivo;
  }

  public String getCuenta() {
    return cuenta;
  }

  public void setCuenta(String cuenta) {
    this.cuenta = cuenta;
  }
}
