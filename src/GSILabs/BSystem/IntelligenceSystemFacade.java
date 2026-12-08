package GSILabs.BSystem;

import GSILabs.BModel.Cliente;
import GSILabs.BModel.Contestacion;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Reservable;
import GSILabs.BModel.Review;
import GSILabs.BModel.Usuario;
import GSILabs.connect.IntelligenceGateway;
import GSILabs.intelligence.AuditAlertLevel;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.BusinessIntelligenceService;
import GSILabs.intelligence.ExpertAuditEngine;
import GSILabs.intelligence.RecommendationEngine;
import GSILabs.intelligence.RecommendationItem;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Fachada de coordinación concurrente para la Práctica 05 que implementa
 * {@link IntelligenceGateway} componiendo {@link PublicBusinessSystem},
 * {@link ExpertAuditEngine}, {@link RecommendationEngine} y
 * {@link BusinessIntelligenceService}.
 *
 * <p>Todas las operaciones sincronizan sobre el monitor de {@link PublicBusinessSystem}
 * para garantizar exclusión mutua total frente a invocaciones concurrentes que lleguen
 * simultáneamente por {@code ClientGateway}, {@code AdminGateway} e {@code IntelligenceGateway}.
 * Además, re-enlaza las entidades deserializadas por RMI con las instancias canónicas
 * del {@link BusinessSystem} subyacente.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class IntelligenceSystemFacade implements IntelligenceGateway {

    private final PublicBusinessSystem publicBusinessSystem;
    private final ExpertAuditEngine auditEngine;
    private final RecommendationEngine recommendationEngine;
    private final BusinessIntelligenceService biService;

    /**
     * Construye la fachada envolviendo un {@link PublicBusinessSystem} existente y
     * creando instancias propias de los motores de inteligencia y BI.
     *
     * @param publicBusinessSystem Fachada pública RMI de negocio (no nula).
     * @throws IllegalArgumentException Si {@code publicBusinessSystem} es nulo.
     */
    public IntelligenceSystemFacade(PublicBusinessSystem publicBusinessSystem) {
        if (publicBusinessSystem == null) {
            throw new IllegalArgumentException("PublicBusinessSystem no puede ser nulo.");
        }
        this.publicBusinessSystem = publicBusinessSystem;
        this.auditEngine = new ExpertAuditEngine();
        this.recommendationEngine = new RecommendationEngine();
        this.biService = new BusinessIntelligenceService();
    }

    /**
     * Devuelve el {@link PublicBusinessSystem} envuelto por esta fachada.
     *
     * @return Fachada pública de negocio.
     */
    public PublicBusinessSystem getPublicBusinessSystem() {
        return publicBusinessSystem;
    }

    /**
     * Devuelve el {@link BusinessSystem} subyacente.
     *
     * @return Núcleo de negocio.
     */
    public BusinessSystem getBusinessSystem() {
        return publicBusinessSystem.getBusinessSystem();
    }

    /**
     * Devuelve el motor experto de auditoría antifraude asociado a esta fachada.
     *
     * @return Instancia de {@link ExpertAuditEngine}.
     */
    public ExpertAuditEngine getAuditEngine() {
        return auditEngine;
    }

    /**
     * Devuelve el motor de recomendación híbrido asociado a esta fachada.
     *
     * @return Instancia de {@link RecommendationEngine}.
     */
    public RecommendationEngine getRecommendationEngine() {
        return recommendationEngine;
    }

    /**
     * Devuelve el servicio de Business Intelligence asociado a esta fachada.
     *
     * @return Instancia de {@link BusinessIntelligenceService}.
     */
    public BusinessIntelligenceService getBiService() {
        return biService;
    }

    @Override
    public BIDashboardSnapshot obtenerSnapshotBI() throws RemoteException {
        synchronized (publicBusinessSystem) {
            return biService.generarSnapshot(getBusinessSystem(), auditEngine, recommendationEngine);
        }
    }

    @Override
    public Local[] obtenerTodosLosLocales() throws RemoteException {
        synchronized (publicBusinessSystem) {
            return getBusinessSystem().obtenerTodosLosLocales();
        }
    }

    @Override
    public Cliente[] obtenerClientes() throws RemoteException {
        synchronized (publicBusinessSystem) {
            List<Cliente> clientes = new ArrayList<>();
            for (Usuario u : getBusinessSystem().obtenerTodosLosUsuarios()) {
                if (u instanceof Cliente) {
                    clientes.add((Cliente) u);
                }
            }
            return clientes.toArray(new Cliente[0]);
        }
    }

    @Override
    public Dueño[] obtenerDuenos() throws RemoteException {
        synchronized (publicBusinessSystem) {
            List<Dueño> duenos = new ArrayList<>();
            for (Usuario u : getBusinessSystem().obtenerTodosLosUsuarios()) {
                if (u instanceof Dueño) {
                    duenos.add((Dueño) u);
                }
            }
            return duenos.toArray(new Dueño[0]);
        }
    }

    @Override
    public Local[] obtenerLocalesDeDueno(String nickDueno) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickDueno == null) {
                return new Local[0];
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickDueno.trim());
            if (!(u instanceof Dueño)) {
                return new Local[0];
            }
            return getBusinessSystem().obtenerLocalesDeDueño((Dueño) u);
        }
    }

    @Override
    public Dueño[] obtenerDuenosDeLocal(Local l) throws RemoteException {
        synchronized (publicBusinessSystem) {
            Local canonico = resolverLocalCanonico(l);
            if (canonico == null) {
                return new Dueño[0];
            }
            return getBusinessSystem().obtenerDueñosDeLocal(canonico);
        }
    }

    @Override
    public Review[] obtenerReviewsDeLocal(Local l) throws RemoteException {
        synchronized (publicBusinessSystem) {
            Local canonico = resolverLocalCanonico(l);
            if (canonico == null) {
                return new Review[0];
            }
            Review[] revs = getBusinessSystem().verReviews(canonico);
            return revs != null ? revs : new Review[0];
        }
    }

    @Override
    public Contestacion obtenerContestacion(Review r) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (r == null) {
                return null;
            }
            return getBusinessSystem().obtenerContestacion(r);
        }
    }

    @Override
    public Reserva[] obtenerReservasDeCliente(String nickCliente) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickCliente == null) {
                return new Reserva[0];
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickCliente.trim());
            if (!(u instanceof Cliente)) {
                return new Reserva[0];
            }
            Reserva[] res = getBusinessSystem().obtenerReservas((Cliente) u);
            return res != null ? res : new Reserva[0];
        }
    }

    @Override
    public Reserva[] obtenerReservasDeLocal(Local l) throws RemoteException {
        synchronized (publicBusinessSystem) {
            Local canonico = resolverLocalCanonico(l);
            if (!(canonico instanceof Reservable)) {
                return new Reserva[0];
            }
            Reserva[] res = getBusinessSystem().obtenerReservas((Reservable) canonico);
            return res != null ? res : new Reserva[0];
        }
    }

    @Override
    public List<RecommendationItem> recomendarLocales(
            String nickCliente,
            String ciudad,
            int maxResultados,
            boolean filtrarSospechosas) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickCliente == null) {
                return Collections.emptyList();
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickCliente.trim());
            if (!(u instanceof Cliente)) {
                return Collections.emptyList();
            }
            Set<Review> excluidas = filtrarSospechosas
                    ? auditEngine.obtenerReviewsSospechosas(
                            getBusinessSystem(), AuditAlertLevel.ALTO.getUmbralMinimo())
                    : Collections.emptySet();
            return recommendationEngine.recomendar(
                    getBusinessSystem(), (Cliente) u, ciudad, maxResultados, excluidas);
        }
    }

    @Override
    public List<AuditFinding> auditarSistema() throws RemoteException {
        synchronized (publicBusinessSystem) {
            return auditEngine.auditarSistema(getBusinessSystem());
        }
    }

    @Override
    public List<AuditDecisionRecord> obtenerHistorialAuditoria() throws RemoteException {
        synchronized (publicBusinessSystem) {
            return new ArrayList<>(auditEngine.getHistorialAuditoria());
        }
    }

    @Override
    public boolean resolverAlertaReview(
            Review r,
            boolean confirmarFraude,
            String operador,
            String motivo) throws RemoteException {
        synchronized (publicBusinessSystem) {
            return auditEngine.registrarDecisionReview(
                    getBusinessSystem(), r, confirmarFraude, operador, motivo);
        }
    }

    @Override
    public boolean resolverAlertaReserva(
            Reserva r,
            boolean confirmarAnomalia,
            String operador,
            String motivo) throws RemoteException {
        synchronized (publicBusinessSystem) {
            return auditEngine.registrarDecisionReserva(
                    getBusinessSystem(), r, confirmarAnomalia, operador, motivo);
        }
    }

    @Override
    public boolean inyectarReviewSospechosaDemo(Local l, int puntuacion) throws RemoteException {
        synchronized (publicBusinessSystem) {
            Local canonico = resolverLocalCanonico(l);
            if (canonico == null) {
                return false;
            }
            boolean ok = Boolean.TRUE.equals(publicBusinessSystem.insertaReviewFalsa(canonico, puntuacion));
            if (ok) {
                auditEngine.registrarEvento(
                        "simulador_demo",
                        "SIMULACION_AUDITORIA",
                        "Review sintética (" + puntuacion + "★) en '" + canonico.getNombre() + "'",
                        60,
                        "Inyección controlada vía AdminGateway.insertaReviewFalsa para prueba del SE.");
            }
            return ok;
        }
    }

    @Override
    public boolean publicarReviewCliente(
            String nickCliente,
            Local l,
            int valoracion,
            String comentario,
            LocalDate fechaVisita) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickCliente == null || l == null || fechaVisita == null) {
                return false;
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickCliente.trim());
            Local canonico = resolverLocalCanonico(l);
            if (!(u instanceof Cliente) || canonico == null) {
                return false;
            }
            try {
                Review nueva = new Review(
                        (Cliente) u,
                        canonico,
                        valoracion,
                        comentario != null ? comentario.trim() : "",
                        fechaVisita,
                        LocalDate.now());
                return getBusinessSystem().nuevaReview(nueva);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
    }

    @Override
    public boolean responderReviewDueno(String nickDueno, Review r, String comentario) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickDueno == null || r == null || comentario == null || comentario.trim().isEmpty()) {
                return false;
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickDueno.trim());
            if (!(u instanceof Dueño)) {
                return false;
            }
            Review canonica = null;
            for (Review rev : getBusinessSystem().obtenerTodasLasReviews()) {
                if (rev.equals(r)) {
                    canonica = rev;
                    break;
                }
            }
            if (canonica == null) {
                return false;
            }
            try {
                Contestacion c = new Contestacion((Dueño) u, canonica, comentario.trim(), LocalDate.now());
                return getBusinessSystem().nuevaContestacion(c, canonica);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
    }

    @Override
    public boolean registrarReservaCliente(
            String nickCliente,
            Local l,
            LocalDate fecha,
            LocalTime hora) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nickCliente == null || l == null || fecha == null || hora == null) {
                return false;
            }
            Usuario u = getBusinessSystem().obtenerUsuario(nickCliente.trim());
            Local canonico = resolverLocalCanonico(l);
            if (!(u instanceof Cliente) || !(canonico instanceof Reservable)) {
                return false;
            }
            return getBusinessSystem().nuevaReserva((Cliente) u, (Reservable) canonico, fecha, hora);
        }
    }

    @Override
    public boolean cancelarReservaCliente(Reserva r) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (r == null) {
                return false;
            }
            return getBusinessSystem().eliminarReserva(r);
        }
    }

    @Override
    public boolean registrarNuevoCliente(
            String nick,
            String password,
            LocalDate fechaNacimiento) throws RemoteException {
        synchronized (publicBusinessSystem) {
            if (nick == null || password == null || fechaNacimiento == null) {
                return false;
            }
            try {
                Cliente nuevo = new Cliente(nick.trim(), password, fechaNacimiento);
                return getBusinessSystem().nuevoUsuario(nuevo);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
    }

    private Local resolverLocalCanonico(Local l) {
        if (l == null || l.getDireccion() == null) {
            return null;
        }
        Local reg = getBusinessSystem().obtenerLocal(l.getDireccion());
        return (reg != null && reg.equals(l)) ? reg : null;
    }
}
