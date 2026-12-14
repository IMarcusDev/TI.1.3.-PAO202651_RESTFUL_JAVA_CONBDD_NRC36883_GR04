package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.EstadosEnum;
import ec.edu.monster.modelos.dto.MovimientoResultado;
import ec.edu.monster.modelos.servicios.MovimientoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller of the deposit screen.
 * GET  /deposito                 -> empty form, or the receipt after a successful deposit
 * POST /deposito paso=revisar    -> validates and shows the confirmation
 * POST /deposito paso=editar     -> back to the form keeping the values
 * POST /deposito paso=confirmar  -> re-validates, calls the REST service and redirects (PRG)
 * revisado y aprobado por Marcos Escobar: amounts in the currency of the account, read with
 * consultarMovimientos (without decimals in JPY).
 */
@WebServlet(name = "DepositoController", urlPatterns = {"/deposito"})
public class DepositoController extends HttpServlet {
  private static final String VISTA = "/WEB-INF/ec/edu/monster/vista/deposito.jsp";
  private static final String RUTA = "/deposito";
  private static final String RUTA_LOGIN = "/login";
  // The server rejected the token: LoginController shows the "session expired" notice
  private static final String RUTA_EXPIRADA = "/login?expirada=1";
  // Session flash key: the receipt survives exactly one redirect
  private static final String FLASH = "comprobanteDeposito";
  private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

  private final transient MovimientoService movimientoService;

  public DepositoController() {
    this(new MovimientoService());
  }

  // Used by the tests to inject a mock model
  DepositoController(MovimientoService movimientoService) {
    this.movimientoService = movimientoService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    String token = token(session);
    if (token == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }
    response.setHeader("Cache-Control", "no-store");

    Object comprobante = session.getAttribute(FLASH);
    if (comprobante != null) {
      session.removeAttribute(FLASH);
      request.setAttribute("comprobante", comprobante);
      render(request, response, "comprobante");
      return;
    }
    render(request, response, "formulario");
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    HttpSession session = request.getSession(false);
    String token = token(session);
    if (token == null) {
      response.sendRedirect(request.getContextPath() + RUTA_LOGIN);
      return;
    }
    response.setHeader("Cache-Control", "no-store");

    String paso = request.getParameter("paso");
    String cuenta = request.getParameter("cuenta");
    String importe = request.getParameter("importe");

    if ("editar".equals(paso)) {
      showForm(request, response, cuenta, importe);
      return;
    }

    // Always validated, also on confirm: hidden fields can be tampered with
    MovimientoForm form = MovimientoForm.deposito(cuenta, importe);
    // revisado y aprobado por Marcos Escobar: currency of the account (consultarMovimientos), so the
    // summary says "30,000 JPY" and a JPY amount with decimals is not sent
    if (form.isValido()) {
      form.enMoneda(movimientoService.monedaDeCuenta(token, form.getCuenta()));
    }
    if (!form.isValido()) {
      request.setAttribute("errores", form.getErrores());
      showForm(request, response, cuenta, importe);
      return;
    }

    if (!"confirmar".equals(paso)) {
      request.setAttribute("cuenta", form.getCuenta());
      request.setAttribute("importe", form.getImporte().toPlainString());
      request.setAttribute("importeFormateado", form.getImporteFormateado());
      render(request, response, "confirmacion");
      return;
    }

    // No employee code: the server takes the employee from the token
    MovimientoResultado resultado =
        movimientoService.deposito(token, form.getCuenta(), form.getImporte());

    if (resultado != null && resultado.estado() == EstadosEnum.SESION_EXPIRADA) {
      // The token is no longer valid: end the web session and log in again
      session.invalidate();
      response.sendRedirect(request.getContextPath() + RUTA_EXPIRADA);
      return;
    }

    if (resultado == null || resultado.estado() != EstadosEnum.OK) {
      request.setAttribute("error", resultado == null
          ? "No se pudo registrar el depósito" : resultado.mensaje());
      showForm(request, response, cuenta, importe);
      return;
    }

    // Only Strings in the session, so it stays Serializable
    Map<String, String> comprobante = new LinkedHashMap<>();
    comprobante.put("operacion", "Depósito");
    comprobante.put("empleado", username(session));
    comprobante.put("cuenta", form.getCuenta());
    comprobante.put("importe", form.getImporteFormateado());
    comprobante.put("idMovimiento", String.valueOf(resultado.numeroMovimiento()));
    if (resultado.nuevoSaldo() != null) {
      // revisado y aprobado por Marcos Escobar: in the currency of the account
      comprobante.put("nuevoSaldo",
          MovimientoForm.formatearImporte(resultado.nuevoSaldo(), form.getMoneda()));
    }
    comprobante.put("fecha", LocalDateTime.now().format(FECHA));
    comprobante.put("mensaje", resultado.mensaje());
    session.setAttribute(FLASH, comprobante);

    // Post/Redirect/Get: a browser refresh never repeats the deposit
    response.sendRedirect(request.getContextPath() + RUTA);
  }

  // Form state keeping what the user typed
  private void showForm(HttpServletRequest request, HttpServletResponse response,
      String cuenta, String importe) throws ServletException, IOException {
    request.setAttribute("cuenta", cuenta);
    request.setAttribute("importe", importe);
    render(request, response, "formulario");
  }

  private void render(HttpServletRequest request, HttpServletResponse response, String vista)
      throws ServletException, IOException {
    request.setAttribute("vista", vista);
    request.getRequestDispatcher(VISTA).forward(request, response);
  }

  // Session token, or null when there is no logged-in user
  private static String token(HttpSession session) {
    if (session == null) {
      return null;
    }
    Object token = session.getAttribute("token");
    return token instanceof String value && !value.isBlank() ? value : null;
  }

  // User name stored by LoginController: the employee who made the deposit
  private static String username(HttpSession session) {
    Object username = session.getAttribute("username");
    return username instanceof String value ? value : "";
  }
}
