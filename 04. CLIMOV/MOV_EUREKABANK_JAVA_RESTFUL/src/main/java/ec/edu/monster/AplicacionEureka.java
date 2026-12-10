package ec.edu.monster;

import android.app.Application;
import android.content.Context;
import ec.edu.monster.config.RestConfig;
import ec.edu.monster.controlador.AgenciaControlador;
import ec.edu.monster.controlador.ClienteControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.controlador.EstablecimientoControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.MovimientosControlador;
import ec.edu.monster.controlador.OperacionControlador;
import ec.edu.monster.controlador.PagoQrControlador;
import ec.edu.monster.controlador.PagosControlador;
import ec.edu.monster.integracion.CachedExchangeRateProvider;
import ec.edu.monster.integracion.ClienteHttpUrlConnection;
import ec.edu.monster.integracion.ExchangeRateProvider;
import ec.edu.monster.integracion.FrankfurterProvider;
import ec.edu.monster.modelos.interfaces.AgenciaRepositorio;
import ec.edu.monster.modelos.interfaces.ClienteRepositorio;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.modelos.interfaces.MovimientoRepositorio;
import ec.edu.monster.modelos.interfaces.PagoQrRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.repositorios.AgenciaRestRepositorio;
import ec.edu.monster.modelos.repositorios.ClienteRestRepositorio;
import ec.edu.monster.modelos.repositorios.LoginRestRepositorio;
import ec.edu.monster.modelos.repositorios.MovimientoRestRepositorio;
import ec.edu.monster.modelos.repositorios.PagoQrRestRepositorio;
import ec.edu.monster.modelos.rest.RestTransporte;
import ec.edu.monster.servicios.EjecutorTareas;
import ec.edu.monster.servicios.RedAndroid;
import ec.edu.monster.servicios.SesionServicio;
import java.util.concurrent.Executors;

public class AplicacionEureka extends Application {

    private SesionServicio sesion;
    private LoginRepositorio loginRepositorio;
    private MovimientoRepositorio movimientoRepositorio;
    private ClienteRepositorio clienteRepositorio;
    private PagoQrRepositorio pagoQrRepositorio;
    private AgenciaRepositorio agenciaRepositorio;
    private ExchangeRateProvider tasas;
    private EjecutorTareas tareas;

    public static AplicacionEureka de(Context contexto) {
        return (AplicacionEureka) contexto.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();

        sesion = new SesionServicio();

        RestTransporte transporte = new RestTransporte();
        VerificadorRed red = new RedAndroid(this);
        loginRepositorio = new LoginRestRepositorio(RestConfig.URL_BASE, transporte, red);
        movimientoRepositorio = new MovimientoRestRepositorio(RestConfig.URL_BASE, transporte, red);
        clienteRepositorio = new ClienteRestRepositorio(RestConfig.URL_BASE, transporte, red);
        pagoQrRepositorio = new PagoQrRestRepositorio(RestConfig.URL_BASE, transporte, red);
        agenciaRepositorio = new AgenciaRestRepositorio(RestConfig.URL_BASE, transporte, red);
        // Una sola caché de tasas para toda la app (30 min); Frankfurter con 5 s y un reintento
        tasas = new CachedExchangeRateProvider(new FrankfurterProvider(new ClienteHttpUrlConnection()),
                CachedExchangeRateProvider.TTL_MS, System::currentTimeMillis);

        tareas = new EjecutorTareas(Executors.newCachedThreadPool());
    }

    public EjecutorTareas getTareas() {
        return tareas;
    }

    public LoginControlador crearLoginControlador() {
        return new LoginControlador(loginRepositorio, sesion);
    }

    public MovimientosControlador crearMovimientosControlador() {
        return new MovimientosControlador(movimientoRepositorio, sesion);
    }

    public OperacionControlador crearOperacionControlador() {
        return new OperacionControlador(movimientoRepositorio, sesion);
    }

    public ClienteControlador crearClienteControlador() {
        return new ClienteControlador(clienteRepositorio, sesion);
    }

    public ConversionControlador crearConversionControlador() {
        return new ConversionControlador(clienteRepositorio, tasas, sesion);
    }

    public AgenciaControlador crearAgenciaControlador() {
        return new AgenciaControlador(agenciaRepositorio, sesion);
    }

    public EstablecimientoControlador crearEstablecimientoControlador() {
        return new EstablecimientoControlador(pagoQrRepositorio, sesion);
    }

    public PagoQrControlador crearPagoQrControlador() {
        return new PagoQrControlador(pagoQrRepositorio, sesion);
    }

    public PagosControlador crearPagosControlador() {
        return new PagosControlador(pagoQrRepositorio, sesion);
    }
}
