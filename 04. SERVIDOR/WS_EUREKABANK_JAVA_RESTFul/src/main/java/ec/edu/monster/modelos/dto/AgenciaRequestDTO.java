package ec.edu.monster.modelos.dto;

import java.math.BigDecimal;

/**
 * Cuerpo JSON común de las operaciones del recurso Agencia. Todos los campos llevan
 * el nombre que tenían los @WebParam del AgenciaWebService SOAP: el token de la
 * sesión viaja dentro del cuerpo.
 *
 * listarAgenciasActivas {}
 * registrarAgencia {token, codigo, nombre, direccion, ciudad, provincia, telefono, correo, latitud, longitud, horario, servicios}
 * listarAgencias {token}
 * cambiarEstadoAgencia {token, codigo, estado}
 */
public class AgenciaRequestDTO {
  private String token;
  private String codigo;
  private String nombre;
  private String direccion;
  private String ciudad;
  private String provincia;
  private String telefono;
  private String correo;
  private BigDecimal latitud;
  private BigDecimal longitud;
  private String horario;
  private String servicios;
  private String estado;

  public AgenciaRequestDTO() {
  }

  public String getToken() {
    return token;
  }

  public void setToken(String token) {
    this.token = token;
  }

  public String getCodigo() {
    return codigo;
  }

  public void setCodigo(String codigo) {
    this.codigo = codigo;
  }

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String nombre) {
    this.nombre = nombre;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String direccion) {
    this.direccion = direccion;
  }

  public String getCiudad() {
    return ciudad;
  }

  public void setCiudad(String ciudad) {
    this.ciudad = ciudad;
  }

  public String getProvincia() {
    return provincia;
  }

  public void setProvincia(String provincia) {
    this.provincia = provincia;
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

  public BigDecimal getLatitud() {
    return latitud;
  }

  public void setLatitud(BigDecimal latitud) {
    this.latitud = latitud;
  }

  public BigDecimal getLongitud() {
    return longitud;
  }

  public void setLongitud(BigDecimal longitud) {
    this.longitud = longitud;
  }

  public String getHorario() {
    return horario;
  }

  public void setHorario(String horario) {
    this.horario = horario;
  }

  public String getServicios() {
    return servicios;
  }

  public void setServicios(String servicios) {
    this.servicios = servicios;
  }

  public String getEstado() {
    return estado;
  }

  public void setEstado(String estado) {
    this.estado = estado;
  }
}
