package GSILabs.connect;

import GSILabs.BModel.Cliente;
import GSILabs.BModel.Contestacion;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Review;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.RecommendationItem;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Interfaz remota RMI de la Práctica 05 que publica los servicios avanzados de
 * Business Intelligence (EIS/OLAP), Recomendación Híbrida (SR), Auditoría con
 * Sistema Experto Antifraude (SE) y gestión operativa integral de clientes y dueños.
 *
 * <p>Convive en el mismo registro RMI de {@link BusinessServer} junto a
 * {@link ClientGateway} y {@link AdminGateway} sin alterar ninguna de las
 * interfaces oficiales de las prácticas anteriores.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public interface IntelligenceGateway extends Remote {

    /**
     * Genera y devuelve la instantánea ejecutiva completa de Business Intelligence
     * (KPIs globales, ranking Bayesiano, cubos OLAP por ciudad y cohorte e insights).
     *
     * @return Instantánea {@link BIDashboardSnapshot}.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    BIDashboardSnapshot obtenerSnapshotBI() throws RemoteException;

    /**
     * Devuelve todos los locales registrados en el sistema.
     *
     * @return Array de locales.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Local[] obtenerTodosLosLocales() throws RemoteException;

    /**
     * Devuelve todos los clientes registrados en el sistema.
     *
     * @return Array de clientes.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Cliente[] obtenerClientes() throws RemoteException;

    /**
     * Devuelve todos los dueños registrados en el sistema.
     *
     * @return Array de dueños.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Dueño[] obtenerDuenos() throws RemoteException;

    /**
     * Devuelve los locales propiedad de un dueño identificado por su nick.
     *
     * @param nickDueno Nick del propietario.
     * @return Array de locales propiedad del dueño.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Local[] obtenerLocalesDeDueno(String nickDueno) throws RemoteException;

    /**
     * Devuelve los propietarios asociados a un local determinado.
     *
     * @param l Local a consultar.
     * @return Array de dueños del local.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Dueño[] obtenerDuenosDeLocal(Local l) throws RemoteException;

    /**
     * Devuelve todas las reviews asociadas a un local.
     *
     * @param l Local a consultar.
     * @return Array de reviews del local (vacío si no tiene o no existe).
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Review[] obtenerReviewsDeLocal(Local l) throws RemoteException;

    /**
     * Recupera la contestación oficial de propietario asociada a una review, si existe.
     *
     * @param r Review a consultar.
     * @return La {@link Contestacion} asociada o {@code null} si no está contestada.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Contestacion obtenerContestacion(Review r) throws RemoteException;

    /**
     * Recupera todas las reservas registradas para un cliente identificado por su nick.
     *
     * @param nickCliente Nick del cliente.
     * @return Array de reservas del cliente.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Reserva[] obtenerReservasDeCliente(String nickCliente) throws RemoteException;

    /**
     * Recupera todas las reservas asociadas a un local reservable.
     *
     * @param l Local a consultar.
     * @return Array de reservas del local (vacío si no es reservable o no tiene reservas).
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    Reserva[] obtenerReservasDeLocal(Local l) throws RemoteException;

    /**
     * Ejecuta el Sistema de Recomendación Híbrido para un cliente concreto.
     *
     * @param nickCliente        Nick del cliente objetivo.
     * @param ciudad             Filtro opcional de ciudad ({@code null} o vacío para todas).
     * @param maxResultados      Número máximo de recomendaciones a devolver.
     * @param filtrarSospechosas Si es {@code true}, excluye reviews marcadas como sospechosas por el SE.
     * @return Lista ordenada de recomendaciones explicadas.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    List<RecommendationItem> recomendarLocales(
            String nickCliente,
            String ciudad,
            int maxResultados,
            boolean filtrarSospechosas) throws RemoteException;

    /**
     * Ejecuta el motor de inferencia del Sistema Experto sobre todo el sistema.
     *
     * @return Lista de hallazgos de auditoría ordenados por puntuación de sospecha.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    List<AuditFinding> auditarSistema() throws RemoteException;

    /**
     * Devuelve el registro histórico de decisiones humanas de auditoría.
     *
     * @return Lista de registros de auditoría del más reciente al más antiguo.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    List<AuditDecisionRecord> obtenerHistorialAuditoria() throws RemoteException;

    /**
     * Aplica una decisión humana de retroalimentación sobre una review auditada.
     *
     * @param r               Review afectada.
     * @param confirmarFraude {@code true} para confirmar fraude y borrar la review;
     *                        {@code false} para descartarla como falso positivo legítimo.
     * @param operador        Identificador del supervisor humano.
     * @param motivo          Justificación documentada.
     * @return {@code true} si la acción se aplicó correctamente.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean resolverAlertaReview(
            Review r,
            boolean confirmarFraude,
            String operador,
            String motivo) throws RemoteException;

    /**
     * Aplica una decisión humana de retroalimentación sobre una reserva auditada.
     *
     * @param r                 Reserva afectada.
     * @param confirmarAnomalia {@code true} para confirmar la anomalía y cancelar la reserva;
     *                          {@code false} para descartarla como falso positivo legítimo.
     * @param operador          Identificador del supervisor humano.
     * @param motivo            Justificación documentada.
     * @return {@code true} si la acción se aplicó correctamente.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean resolverAlertaReserva(
            Reserva r,
            boolean confirmarAnomalia,
            String operador,
            String motivo) throws RemoteException;

    /**
     * Inyecta una review sintética mediante {@code AdminGateway.insertaReviewFalsa}
     * para demostraciones en vivo de detección por el Sistema Experto.
     *
     * @param l          Local objetivo.
     * @param puntuacion Valoración ({@code 0..5}).
     * @return {@code true} si la review sintética se insertó correctamente.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean inyectarReviewSospechosaDemo(Local l, int puntuacion) throws RemoteException;

    /**
     * Publica una nueva review en nombre de un cliente registrado.
     *
     * @param nickCliente Nick del cliente.
     * @param l           Local valorado.
     * @param valoracion  Puntuación ({@code 0..5}).
     * @param comentario  Texto de la opinión.
     * @param fechaVisita Fecha de la visita.
     * @return {@code true} si se insertó correctamente.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean publicarReviewCliente(
            String nickCliente,
            Local l,
            int valoracion,
            String comentario,
            LocalDate fechaVisita) throws RemoteException;

    /**
     * Publica la contestación oficial de un dueño a una review de uno de sus locales.
     *
     * @param nickDueno  Nick del dueño.
     * @param r          Review a contestar.
     * @param comentario Texto de la contestación.
     * @return {@code true} si se registró la contestación.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean responderReviewDueno(String nickDueno, Review r, String comentario) throws RemoteException;

    /**
     * Registra una nueva reserva futura para un cliente en un local reservable.
     *
     * @param nickCliente Nick del cliente.
     * @param l           Local reservable ({@code Bar} o {@code Restaurante}).
     * @param fecha       Fecha futura de la reserva.
     * @param hora        Hora de la reserva.
     * @return {@code true} si la reserva fue aceptada.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean registrarReservaCliente(
            String nickCliente,
            Local l,
            LocalDate fecha,
            LocalTime hora) throws RemoteException;

    /**
     * Cancela una reserva existente en el sistema.
     *
     * @param r Reserva a cancelar.
     * @return {@code true} si existía y se eliminó.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean cancelarReservaCliente(Reserva r) throws RemoteException;

    /**
     * Da de alta un nuevo cliente en el sistema.
     *
     * @param nick            Nick único (mínimo 3 caracteres).
     * @param password        Contraseña no vacía.
     * @param fechaNacimiento Fecha de nacimiento (edad mínima 14 años).
     * @return {@code true} si el alta tuvo éxito.
     * @throws RemoteException Si se produce un error de comunicación RMI.
     */
    boolean registrarNuevoCliente(String nick, String password, LocalDate fechaNacimiento) throws RemoteException;
}
