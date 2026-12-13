package ec.edu.monster.config;

import ec.edu.monster.BuildConfig;

public final class RestConfig {

    /** Se define en gradle.properties (propiedad "servidor"). */
    public static final String URL_BASE = BuildConfig.URL_SERVIDOR;

    public static final String RECURSO_LOGIN = "Login";
    public static final String RECURSO_MOVIMIENTO = "Movimiento";
    public static final String RECURSO_CLIENTE = "Cliente";
    public static final String RECURSO_PAGO_QR = "PagoQr";
    public static final String RECURSO_AGENCIA = "Agencia";
    // revisado y aprobado por Marcos Escobar
    public static final String RECURSO_CONVERSION = "Conversion";
    /** User-Agent propio para los teselas de OpenStreetMap y OSRM (política de uso de OSM). */
    public static final String AGENTE_USUARIO = "EurekaBank-Movil/" + BuildConfig.VERSION_NAME + " (ESPE NRC36883)";

    /** RNF-007: el cliente deja de esperar a los 15 segundos. */
    public static final int TIEMPO_ESPERA_SEGUNDOS = 15;
    public static final int TIEMPO_ESPERA_MS = TIEMPO_ESPERA_SEGUNDOS * 1000;

    private RestConfig() { }
}
