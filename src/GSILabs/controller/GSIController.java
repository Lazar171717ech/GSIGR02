package GSILabs.controller;

import GSILabs.BModel.Cliente;
import GSILabs.BModel.Contestacion;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;
import GSILabs.BSystem.IntelligenceSystemFacade;
import GSILabs.BSystem.PublicBusinessSystem;
import GSILabs.connect.BusinessServer;
import GSILabs.connect.IntelligenceGateway;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.DemoScenarioBuilder;
import GSILabs.intelligence.RecommendationItem;
import GSILabs.persistence.BIReportExporter;
import java.io.File;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Controlador principal de la arquitectura MVC / 3-Tier (Tema 2.a y Tema 3.c).
 *
 * <p>Desacopla completamente la interfaz gráfica ({@code GSILabs.view}) del modo de
 * acceso al sistema de información, permitiendo conmutar dinámicamente entre:
 * <ul>
 *   <li><b>Modo Local Autónomo</b>: opera sobre una instancia local de
 *       {@link IntelligenceSystemFacade} con soporte directo para carga/guardado XML,
 *       importación masiva ODS y cambio de escenario de demostración.</li>
 *   <li><b>Modo Distribuido RMI</b>: delega las operaciones en un servidor remoto
 *       {@link BusinessServer} a través de {@link IntelligenceGateway}, incorporando
 *       renovación automática del stub ante caídas/reinicios del servidor.</li>
 * </ul>
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class GSIController {

    private IntelligenceSystemFacade localFacade;
    private IntelligenceGateway remoteGateway;
    private boolean modoRemoto;
    private String remoteHost = "localhost";
    private int remotePort = BusinessServer.DEFAULT_PORT;
    private String remoteTag = BusinessServer.INTELLIGENCE_GATEWAY_TAG;

    /**
     * Interfaz funcional interna para encapsular invocaciones con reconexión automática RMI.
     *
     * @param <T> Tipo de retorno de la operación.
     */
    @FunctionalInterface
    private interface RemoteCall<T> {
        T execute(IntelligenceGateway gw) throws RemoteException;
    }

    /**
     * Crea un controlador en modo local inicializado con el escenario enriquecido
     * de demostración de la Práctica 05 ({@link DemoScenarioBuilder#crearSistemaEnriquecido()}).
     */
    public GSIController() {
        this(DemoScenarioBuilder.crearSistemaEnriquecido());
    }

    /**
     * Crea un controlador en modo local envolviendo un {@link BusinessSystem} concreto.
     *
     * @param initialSystem Sistema de negocio inicial (si es {@code null}, se crea vacío).
     */
    public GSIController(BusinessSystem initialSystem) {
        BusinessSystem bs = initialSystem != null ? initialSystem : new BusinessSystem();
        this.localFacade = new IntelligenceSystemFacade(new PublicBusinessSystem(bs));
        this.modoRemoto = false;
    }

    /**
     * Indica si el controlador está conectado actualmente a un servidor RMI remoto.
     *
     * @return {@code true} en modo remoto RMI; {@code false} en modo local autónomo.
     */
    public boolean isModoRemoto() {
        return modoRemoto;
    }

    /**
     * Devuelve el host RMI configurado actualmente.
     *
     * @return Dirección o nombre del host remoto.
     */
    public String getRemoteHost() {
        return remoteHost;
    }

    /**
     * Devuelve el puerto RMI configurado actualmente.
     *
     * @return Puerto del registro RMI.
     */
    public int getRemotePort() {
        return remotePort;
    }

    /**
     * Devuelve el tag RMI configurado actualmente.
     *
     * @return Identificador del stub en el registro RMI.
     */
    public String getRemoteTag() {
        return remoteTag;
    }

    /**
     * Devuelve una descripción breve del estado de conexión actual para la barra superior de la GUI.
     *
     * @return Etiqueta de estado legible.
     */
    public String getEstadoConexionTexto() {
        if (modoRemoto) {
            return "RMI CONECTADO (" + remoteHost + ":" + remotePort + "/" + remoteTag + ")";
        }
        return "MODO LOCAL AUTÓNOMO";
    }

    /**
     * Devuelve la fachada local subyacente (útil en modo local para diagnósticos y pruebas).
     *
     * @return Fachada local {@link IntelligenceSystemFacade}.
     */
    public IntelligenceSystemFacade getLocalFacade() {
        return localFacade;
    }

    /**
     * Establece conexión con un servidor RMI remoto bajo el tag especificado y conmuta
     * el controlador a modo distribuido.
     *
     * @param host   Dirección IP o hostname del servidor RMI.
     * @param puerto Puerto del registro RMI (habitualmente {@code 1099}).
     * @param tag    Identificador publicado (habitualmente {@code "IntelligenceGateway"}).
     * @throws Exception Si el servidor no está accesible, el tag no existe o la interfaz no coincide.
     */
    public void conectarRMI(String host, int puerto, String tag) throws Exception {
        String hostLimpio = (host != null && !host.trim().isEmpty()) ? host.trim() : "localhost";
        int puertoValido = (puerto >= 1 && puerto <= 65535) ? puerto : BusinessServer.DEFAULT_PORT;
        String tagLimpio = (tag != null && !tag.trim().isEmpty())
                ? tag.trim()
                : BusinessServer.INTELLIGENCE_GATEWAY_TAG;

        IntelligenceGateway gw = realizarLookup(hostLimpio, puertoValido, tagLimpio);
        // Verificación ligera de conectividad
        gw.obtenerTodosLosLocales();

        this.remoteHost = hostLimpio;
        this.remotePort = puertoValido;
        this.remoteTag = tagLimpio;
        this.remoteGateway = gw;
        this.modoRemoto = true;
    }

    /**
     * Desconecta del servidor remoto RMI y regresa al modo local autónomo.
     */
    public void volverAModoLocal() {
        this.remoteGateway = null;
        this.modoRemoto = false;
    }

    /**
     * Carga en modo local el escenario enriquecido multi-ciudad de demostración BI/SE/SR.
     */
    public void cargarEscenarioEnriquecidoLocal() {
        volverAModoLocal();
        this.localFacade = new IntelligenceSystemFacade(
                new PublicBusinessSystem(DemoScenarioBuilder.crearSistemaEnriquecido()));
    }

    /**
     * Carga en modo local el escenario estándar de la Práctica 04
     * ({@link BusinessServer#crearSistemaPoblado()}).
     */
    public void cargarEscenarioP04Local() {
        volverAModoLocal();
        this.localFacade = new IntelligenceSystemFacade(
                new PublicBusinessSystem(BusinessServer.crearSistemaPoblado()));
    }

    /**
     * Importa bares desde un fichero ODS en modo local reutilizando {@link BusinessSystem#importaBares(File)}.
     *
     * @param odsFile Fichero {@code .ods} de entrada.
     * @return Número de bares importados, o {@code -1} si está en modo remoto o el fichero es inválido.
     */
    public int importarBaresODS(File odsFile) {
        if (modoRemoto || odsFile == null || !odsFile.isFile()) {
            return -1;
        }
        synchronized (localFacade.getPublicBusinessSystem()) {
            return localFacade.getBusinessSystem().importaBares(odsFile);
        }
    }

    /**
     * Carga un fichero XML completo del sistema en modo local reutilizando
     * {@link BusinessSystem#loadXMLFile(File)}.
     *
     * @param xmlFile Fichero {@code .xml} a cargar.
     * @return {@code true} si el XML fue cargado válidamente en modo local.
     */
    public boolean cargarSistemaXML(File xmlFile) {
        if (modoRemoto || xmlFile == null || !xmlFile.isFile()) {
            return false;
        }
        synchronized (localFacade.getPublicBusinessSystem()) {
            boolean ok = localFacade.getBusinessSystem().loadXMLFile(xmlFile);
            if (ok) {
                localFacade.getAuditEngine().reiniciarEstadoSupervision();
            }
            return ok;
        }
    }

    /**
     * Guarda el estado completo del {@link BusinessSystem} local a un fichero XML.
     *
     * @param xmlFile Fichero {@code .xml} de destino.
     * @return {@code true} si se guardó correctamente en modo local.
     */
    public boolean guardarSistemaXML(File xmlFile) {
        if (modoRemoto || xmlFile == null) {
            return false;
        }
        synchronized (localFacade.getPublicBusinessSystem()) {
            return localFacade.getBusinessSystem().saveToXML(xmlFile);
        }
    }

    /**
     * Obtiene la instantánea ejecutiva completa de Business Intelligence.
     *
     * @return Instantánea {@link BIDashboardSnapshot}.
     * @throws RemoteException Si falla la comunicación remota incluso tras reintento de reconexión.
     */
    public BIDashboardSnapshot obtenerSnapshotBI() throws RemoteException {
        return ejecutar(IntelligenceGateway::obtenerSnapshotBI);
    }

    /**
     * Devuelve todos los locales activos.
     *
     * @return Array de locales.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Local[] obtenerTodosLosLocales() throws RemoteException {
        return ejecutar(IntelligenceGateway::obtenerTodosLosLocales);
    }

    /**
     * Devuelve todos los clientes registrados.
     *
     * @return Array de clientes.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Cliente[] obtenerClientes() throws RemoteException {
        return ejecutar(IntelligenceGateway::obtenerClientes);
    }

    /**
     * Devuelve todos los dueños registrados.
     *
     * @return Array de dueños.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Dueño[] obtenerDuenos() throws RemoteException {
        return ejecutar(IntelligenceGateway::obtenerDuenos);
    }

    /**
     * Devuelve los locales pertenecientes a un dueño.
     *
     * @param nickDueno Nick del dueño.
     * @return Array de locales del dueño.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Local[] obtenerLocalesDeDueno(String nickDueno) throws RemoteException {
        return ejecutar(gw -> gw.obtenerLocalesDeDueno(nickDueno));
    }

    /**
     * Devuelve los dueños asociados a un local.
     *
     * @param l Local consultado.
     * @return Array de dueños del local.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Dueño[] obtenerDuenosDeLocal(Local l) throws RemoteException {
        return ejecutar(gw -> gw.obtenerDuenosDeLocal(l));
    }

    /**
     * Devuelve las reviews asociadas a un local.
     *
     * @param l Local consultado.
     * @return Array de reviews.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Review[] obtenerReviewsDeLocal(Local l) throws RemoteException {
        return ejecutar(gw -> gw.obtenerReviewsDeLocal(l));
    }

    /**
     * Devuelve la contestación oficial de una review si existe.
     *
     * @param r Review consultada.
     * @return Contestación asociada o {@code null}.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Contestacion obtenerContestacion(Review r) throws RemoteException {
        return ejecutar(gw -> gw.obtenerContestacion(r));
    }

    /**
     * Devuelve las reservas de un cliente.
     *
     * @param nickCliente Nick del cliente.
     * @return Array de reservas del cliente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Reserva[] obtenerReservasDeCliente(String nickCliente) throws RemoteException {
        return ejecutar(gw -> gw.obtenerReservasDeCliente(nickCliente));
    }

    /**
     * Devuelve las reservas de un local reservable.
     *
     * @param l Local consultado.
     * @return Array de reservas del local.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public Reserva[] obtenerReservasDeLocal(Local l) throws RemoteException {
        return ejecutar(gw -> gw.obtenerReservasDeLocal(l));
    }

    /**
     * Solicita recomendaciones híbridas personalizadas para un cliente.
     *
     * @param nickCliente        Nick del cliente.
     * @param ciudad             Filtro opcional de ciudad.
     * @param maxResultados      Máximo de resultados.
     * @param filtrarSospechosas Activa el escudo antifraude en el recomendador.
     * @return Lista ordenada de {@link RecommendationItem}.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public List<RecommendationItem> recomendarLocales(
            String nickCliente,
            String ciudad,
            int maxResultados,
            boolean filtrarSospechosas) throws RemoteException {
        return ejecutar(gw -> gw.recomendarLocales(nickCliente, ciudad, maxResultados, filtrarSospechosas));
    }

    /**
     * Ejecuta la auditoría completa del Sistema Experto Antifraude.
     *
     * @return Lista ordenada de hallazgos.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public List<AuditFinding> auditarSistema() throws RemoteException {
        return ejecutar(IntelligenceGateway::auditarSistema);
    }

    /**
     * Recupera el historial de decisiones humanas de auditoría.
     *
     * @return Lista de {@link AuditDecisionRecord}.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public List<AuditDecisionRecord> obtenerHistorialAuditoria() throws RemoteException {
        return ejecutar(IntelligenceGateway::obtenerHistorialAuditoria);
    }

    /**
     * Resuelve una alerta de auditoría sobre una review mediante supervisión humana.
     *
     * @param r               Review afectada.
     * @param confirmarFraude {@code true} para eliminar fraude; {@code false} para falso positivo.
     * @param operador        Identificador del supervisor.
     * @param motivo          Justificación de la decisión.
     * @return {@code true} si la acción se ejecutó correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean resolverAlertaReview(
            Review r,
            boolean confirmarFraude,
            String operador,
            String motivo) throws RemoteException {
        return ejecutar(gw -> gw.resolverAlertaReview(r, confirmarFraude, operador, motivo));
    }

    /**
     * Resuelve una alerta de auditoría sobre una reserva mediante supervisión humana.
     *
     * @param r                 Reserva afectada.
     * @param confirmarAnomalia {@code true} para cancelar la reserva anómala;
     *                          {@code false} para marcarla como falso positivo legítimo.
     * @param operador          Identificador del supervisor.
     * @param motivo            Justificación de la decisión.
     * @return {@code true} si la acción se ejecutó correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean resolverAlertaReserva(
            Reserva r,
            boolean confirmarAnomalia,
            String operador,
            String motivo) throws RemoteException {
        return ejecutar(gw -> gw.resolverAlertaReserva(r, confirmarAnomalia, operador, motivo));
    }

    /**
     * Inyecta una review sintética controlada para demostración del Sistema Experto.
     *
     * @param l          Local objetivo.
     * @param puntuacion Puntuación {@code 0..5}.
     * @return {@code true} si la inyección tuvo éxito.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean inyectarReviewSospechosaDemo(Local l, int puntuacion) throws RemoteException {
        return ejecutar(gw -> gw.inyectarReviewSospechosaDemo(l, puntuacion));
    }

    /**
     * Publica una nueva review de cliente.
     *
     * @param nickCliente Nick del cliente.
     * @param l           Local valorado.
     * @param valoracion  Puntuación {@code 0..5}.
     * @param comentario  Texto de la valoración.
     * @param fechaVisita Fecha de la visita.
     * @return {@code true} si se insertó correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean publicarReviewCliente(
            String nickCliente,
            Local l,
            int valoracion,
            String comentario,
            LocalDate fechaVisita) throws RemoteException {
        return ejecutar(gw -> gw.publicarReviewCliente(nickCliente, l, valoracion, comentario, fechaVisita));
    }

    /**
     * Publica la contestación oficial de un propietario a una review.
     *
     * @param nickDueno  Nick del dueño.
     * @param r          Review contestada.
     * @param comentario Texto de respuesta.
     * @return {@code true} si se registró correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean responderReviewDueno(String nickDueno, Review r, String comentario) throws RemoteException {
        return ejecutar(gw -> gw.responderReviewDueno(nickDueno, r, comentario));
    }

    /**
     * Registra una nueva reserva futura de cliente.
     *
     * @param nickCliente Nick del cliente.
     * @param l           Local reservable.
     * @param fecha       Fecha futura.
     * @param hora        Hora de reserva.
     * @return {@code true} si la reserva se registró.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean registrarReservaCliente(
            String nickCliente,
            Local l,
            LocalDate fecha,
            LocalTime hora) throws RemoteException {
        return ejecutar(gw -> gw.registrarReservaCliente(nickCliente, l, fecha, hora));
    }

    /**
     * Cancela una reserva existente.
     *
     * @param r Reserva a cancelar.
     * @return {@code true} si se eliminó correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean cancelarReservaCliente(Reserva r) throws RemoteException {
        return ejecutar(gw -> gw.cancelarReservaCliente(r));
    }

    /**
     * Registra un nuevo cliente en el sistema.
     *
     * @param nick            Nick único.
     * @param password        Contraseña.
     * @param fechaNacimiento Fecha de nacimiento.
     * @return {@code true} si se dio de alta correctamente.
     * @throws RemoteException Si falla la comunicación remota.
     */
    public boolean registrarNuevoCliente(
            String nick,
            String password,
            LocalDate fechaNacimiento) throws RemoteException {
        return ejecutar(gw -> gw.registrarNuevoCliente(nick, password, fechaNacimiento));
    }

    /**
     * Exporta el informe ejecutivo actual en el formato indicado ({@code "ODS"},
     * {@code "JSON"}, {@code "CSV"} o {@code "XML"}). Funciona tanto en modo local
     * como en modo remoto RMI al descargar previamente la instantánea BI y la auditoría.
     *
     * @param formato Formato deseado ({@code ODS}, {@code JSON}, {@code CSV}, {@code XML}).
     * @param destino Fichero de salida.
     * @return {@code true} si el informe se generó con éxito.
     * @throws RemoteException Si falla la obtención remota de datos.
     */
    public boolean exportarInformeBI(String formato, File destino) throws RemoteException {
        if (formato == null || destino == null) {
            return false;
        }
        BIDashboardSnapshot snap = obtenerSnapshotBI();
        List<AuditFinding> findings = auditarSistema();
        String fmt = formato.trim().toUpperCase();
        switch (fmt) {
            case "ODS":
                return BIReportExporter.exportToODS(snap, findings, destino);
            case "JSON":
                return BIReportExporter.exportToJSON(snap, findings, destino);
            case "CSV":
                return BIReportExporter.exportToCSV(snap, destino);
            case "XML":
                List<AuditDecisionRecord> log = obtenerHistorialAuditoria();
                return BIReportExporter.exportToXML(snap, findings, log, destino);
            default:
                return false;
        }
    }

    private <T> T ejecutar(RemoteCall<T> llamada) throws RemoteException {
        if (!modoRemoto) {
            return llamada.execute(localFacade);
        }
        try {
            if (remoteGateway == null) {
                remoteGateway = realizarLookup(remoteHost, remotePort, remoteTag);
            }
            return llamada.execute(remoteGateway);
        } catch (RemoteException primerError) {
            // Intento automático de reconexión y renovación de stub (tolerancia a reinicio del servidor)
            try {
                remoteGateway = realizarLookup(remoteHost, remotePort, remoteTag);
                return llamada.execute(remoteGateway);
            } catch (Exception segundoError) {
                remoteGateway = null;
                if (segundoError instanceof RemoteException) {
                    throw (RemoteException) segundoError;
                }
                throw new RemoteException("Error al reconectar con el servidor RMI: " + segundoError.getMessage(), segundoError);
            }
        } catch (Exception e) {
            throw new RemoteException("Error en la conexión RMI: " + e.getMessage(), e);
        }
    }

    private static IntelligenceGateway realizarLookup(String host, int puerto, String tag)
            throws RemoteException, NotBoundException {
        Registry reg = LocateRegistry.getRegistry(host, puerto);
        Remote obj = reg.lookup(tag);
        if (!(obj instanceof IntelligenceGateway)) {
            throw new RemoteException("El objeto publicado bajo '" + tag
                    + "' no implementa IntelligenceGateway (" + obj.getClass().getName() + ").");
        }
        return (IntelligenceGateway) obj;
    }
}
