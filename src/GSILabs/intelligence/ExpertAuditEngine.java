package GSILabs.intelligence;

import GSILabs.BModel.Cliente;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Sistema Experto basado en reglas para la auditoría de calidad de datos y la detección
 * de anomalías y fraude sobre reviews y reservas del sistema de ocio (Tema 4.a).
 *
 * <p>Implementa los cuatro componentes arquitectónicos clásicos de un Sistema Experto:
 * <ul>
 *   <li><b>Base de conocimiento</b>: colección extensible de 7 reglas heurísticas ({@link AuditRule}).</li>
 *   <li><b>Módulo de inferencia</b>: evalúa hechos del {@link BusinessSystem}, agrega evidencias y clasifica alertas.</li>
 *   <li><b>Interfaz de explicación</b>: genera trazas comprensibles ({@link AuditRuleResult}) de cada conclusión.</li>
 *   <li><b>Módulo de retroalimentación y trazabilidad</b>: incorpora decisiones humanas (falsos positivos y fraude confirmado)
 *       en un registro inmutable de auditoría ({@link AuditDecisionRecord}).</li>
 * </ul>
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class ExpertAuditEngine {

    private final List<AuditRule> baseConocimiento = new ArrayList<>();
    private final Set<String> falsosPositivosVerificados = new HashSet<>();
    private final Set<String> falsosPositivosReservas = new HashSet<>();
    private final List<AuditDecisionRecord> historialAuditoria = new ArrayList<>();

    /**
     * Construye el Sistema Experto cargando las 7 reglas heurísticas estándar
     * de auditoría de reviews y reservas.
     */
    public ExpertAuditEngine() {
        inicializarReglasPorDefecto();
    }

    /**
     * Añade una regla personalizada a la base de conocimiento del sistema experto.
     *
     * @param regla Nueva regla a incorporar (se ignora si es {@code null}).
     */
    public synchronized void agregarRegla(AuditRule regla) {
        if (regla != null) {
            baseConocimiento.add(regla);
        }
    }

    /**
     * Devuelve una vista inmodificable de las reglas actualmente cargadas en la base de conocimiento.
     *
     * @return Lista de reglas registradas.
     */
    public synchronized List<AuditRule> getBaseConocimiento() {
        return Collections.unmodifiableList(new ArrayList<>(baseConocimiento));
    }

    /**
     * Ejecuta el motor de inferencia completo sobre todas las reviews y reservas del
     * {@link BusinessSystem} proporcionado.
     *
     * @param bs Sistema de negocio a auditar.
     * @return Lista de {@link AuditFinding} ordenada descendentemente por puntuación de sospecha.
     */
    public synchronized List<AuditFinding> auditarSistema(BusinessSystem bs) {
        List<AuditFinding> hallazgos = new ArrayList<>();
        if (bs == null) {
            return hallazgos;
        }

        // 1. Auditoría de reviews
        for (Review review : bs.obtenerTodasLasReviews()) {
            AuditFinding f = evaluarReview(review, bs);
            if (f != null) {
                hallazgos.add(f);
            }
        }

        // 2. Auditoría de reservas
        for (Reserva reserva : bs.obtenerTodasLasReservas()) {
            AuditFinding f = evaluarReserva(reserva, bs);
            if (f != null && (f.getPuntuacionSospecha() > 0 || f.isVerificadaLegitima())) {
                hallazgos.add(f);
            }
        }

        hallazgos.sort(Comparator
                .comparingInt(AuditFinding::getPuntuacionSospecha).reversed()
                .thenComparing(AuditFinding::getTipoObjetivo)
                .thenComparing(AuditFinding::getNombreLocal));
        return hallazgos;
    }

    /**
     * Evalúa una review individual aplicando todas las reglas de la base de conocimiento.
     *
     * @param review Review objetivo.
     * @param bs     Sistema de negocio completo.
     * @return Hallazgo de auditoría correspondiente, o {@code null} si {@code review} es nula.
     */
    public synchronized AuditFinding evaluarReview(Review review, BusinessSystem bs) {
        if (review == null || bs == null) {
            return null;
        }
        String clave = construirClaveReview(review);
        boolean verificada = falsosPositivosVerificados.contains(clave);
        List<AuditRuleResult> evidencias = new ArrayList<>();
        int suma = 0;

        for (AuditRule regla : baseConocimiento) {
            AuditRuleResult res = regla.evaluarReview(review, bs);
            if (res != null) {
                evidencias.add(res);
                suma += res.getPuntosRiesgo();
            }
        }

        int puntuacionFinal = verificada ? 0 : Math.min(100, suma);
        AuditAlertLevel nivel = AuditAlertLevel.desdePuntuacion(puntuacionFinal);

        String resumen;
        if (verificada) {
            resumen = "Verificada manualmente como legítima por un supervisor (falso positivo descartado).";
        } else if (evidencias.isEmpty()) {
            resumen = "Sin anomalías detectadas por la base de conocimiento.";
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < evidencias.size(); i++) {
                if (i > 0) {
                    sb.append(" | ");
                }
                sb.append(evidencias.get(i).getCodigoRegla())
                        .append(" (+")
                        .append(evidencias.get(i).getPuntosRiesgo())
                        .append(")");
            }
            resumen = sb.toString();
        }

        return new AuditFinding(
                AuditFinding.TIPO_REVIEW,
                review,
                null,
                puntuacionFinal,
                nivel,
                evidencias,
                resumen,
                verificada);
    }

    /**
     * Evalúa una reserva individual aplicando todas las reglas aplicables de la base de conocimiento.
     *
     * @param reserva Reserva objetivo.
     * @param bs      Sistema de negocio completo.
     * @return Hallazgo de auditoría para la reserva, o {@code null} si algún argumento es nulo.
     */
    public synchronized AuditFinding evaluarReserva(Reserva reserva, BusinessSystem bs) {
        if (reserva == null || bs == null) {
            return null;
        }
        String clave = construirClaveReserva(reserva);
        boolean verificada = falsosPositivosReservas.contains(clave);
        List<AuditRuleResult> evidencias = new ArrayList<>();
        int suma = 0;
        for (AuditRule regla : baseConocimiento) {
            AuditRuleResult res = regla.evaluarReserva(reserva, bs);
            if (res != null) {
                evidencias.add(res);
                suma += res.getPuntosRiesgo();
            }
        }
        int puntuacionFinal = verificada ? 0 : Math.min(100, suma);
        AuditAlertLevel nivel = AuditAlertLevel.desdePuntuacion(puntuacionFinal);

        String resumen;
        if (verificada) {
            resumen = "Verificada manualmente como legítima por un supervisor (falso positivo descartado).";
        } else if (evidencias.isEmpty()) {
            resumen = "Reserva coherente sin conflictos detectados.";
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < evidencias.size(); i++) {
                if (i > 0) {
                    sb.append(" | ");
                }
                sb.append(evidencias.get(i).getCodigoRegla())
                        .append(" (+")
                        .append(evidencias.get(i).getPuntosRiesgo())
                        .append(")");
            }
            resumen = sb.toString();
        }

        return new AuditFinding(
                AuditFinding.TIPO_RESERVA,
                null,
                reserva,
                puntuacionFinal,
                nivel,
                evidencias,
                resumen,
                verificada);
    }

    /**
     * Devuelve el conjunto de reviews cuya puntuación de sospecha alcanza o supera
     * el umbral especificado. Permite al motor BI y al recomendador filtrar ruido fraudulento.
     *
     * @param bs            Sistema de negocio a analizar.
     * @param umbralMinimo  Umbral mínimo de sospecha (habitualmente {@code 50} para nivel ALTO/CRÍTICO).
     * @return Conjunto de reviews consideradas sospechosas.
     */
    public synchronized Set<Review> obtenerReviewsSospechosas(BusinessSystem bs, int umbralMinimo) {
        Set<Review> sospechosas = new HashSet<>();
        if (bs == null) {
            return sospechosas;
        }
        for (Review r : bs.obtenerTodasLasReviews()) {
            AuditFinding f = evaluarReview(r, bs);
            if (f != null && !f.isVerificadaLegitima() && f.getPuntuacionSospecha() >= umbralMinimo) {
                sospechosas.add(r);
            }
        }
        return sospechosas;
    }

    /**
     * Registra la retroalimentación humana sobre una review auditada.
     * Si {@code confirmarFraude} es {@code true}, elimina la contestación asociada (si existe)
     * y la review del sistema. Si es {@code false}, marca la review como falso positivo
     * verificado para que no genere futuras alertas.
     *
     * @param bs              Sistema de negocio sobre el que actuar.
     * @param r               Review afectada.
     * @param confirmarFraude {@code true} para confirmar fraude y eliminar la review;
     *                        {@code false} para descartarla como falso positivo legítimo.
     * @param operador        Identificador del supervisor humano.
     * @param motivo          Justificación documentada de la decisión.
     * @return {@code true} si la acción se ejecutó correctamente; {@code false} si la review no existe.
     */
    public synchronized boolean registrarDecisionReview(
            BusinessSystem bs,
            Review r,
            boolean confirmarFraude,
            String operador,
            String motivo) {
        if (bs == null || r == null) {
            return false;
        }
        Review canonica = localizarReviewCanonica(bs, r);
        if (canonica == null) {
            return false;
        }

        AuditFinding previo = evaluarReview(canonica, bs);
        int scorePrevio = previo != null ? previo.getPuntuacionSospecha() : 0;
        String descObjetivo = "Review de '" + canonica.getCliente().getNick()
                + "' en '" + canonica.getLocal().getNombre()
                + "' (" + canonica.getFechaVisita() + ", " + canonica.getValoracion() + "★)";

        if (confirmarFraude) {
            if (bs.tieneContestacion(canonica)) {
                bs.eliminaContestacion(canonica);
            }
            boolean eliminada = bs.eliminaReview(canonica);
            if (eliminada) {
                falsosPositivosVerificados.remove(construirClaveReview(canonica));
                String justificacion = (motivo != null && !motivo.trim().isEmpty())
                        ? motivo.trim()
                        : "Fraude confirmado por supervisor tras análisis de evidencias.";
                historialAuditoria.add(new AuditDecisionRecord(
                        LocalDateTime.now(),
                        operador,
                        "CONFIRMAR_FRAUDE",
                        descObjetivo,
                        scorePrevio,
                        justificacion));
            }
            return eliminada;
        } else {
            falsosPositivosVerificados.add(construirClaveReview(canonica));
            String justificacion = (motivo != null && !motivo.trim().isEmpty())
                    ? motivo.trim()
                    : "Validada como opinión auténtica por supervisor (falso positivo).";
            historialAuditoria.add(new AuditDecisionRecord(
                    LocalDateTime.now(),
                    operador,
                    "DESCARTAR_FALSO_POSITIVO",
                    descObjetivo,
                    scorePrevio,
                    justificacion));
            return true;
        }
    }

    /**
     * Registra la retroalimentación humana sobre una reserva auditada.
     * Si {@code confirmarAnomalia} es {@code true}, cancela y elimina la reserva del sistema.
     * Si es {@code false}, marca la reserva como falso positivo verificado para que no
     * genere futuras alertas.
     *
     * @param bs                Sistema de negocio sobre el que actuar.
     * @param reserva           Reserva afectada.
     * @param confirmarAnomalia {@code true} para confirmar la anomalía y eliminar la reserva;
     *                          {@code false} para descartarla como falso positivo legítimo.
     * @param operador          Identificador del supervisor humano.
     * @param motivo            Justificación documentada de la decisión.
     * @return {@code true} si la acción se ejecutó correctamente; {@code false} si la reserva no existe.
     */
    public synchronized boolean registrarDecisionReserva(
            BusinessSystem bs,
            Reserva reserva,
            boolean confirmarAnomalia,
            String operador,
            String motivo) {
        if (bs == null || reserva == null) {
            return false;
        }
        Reserva canonica = localizarReservaCanonica(bs, reserva);
        if (canonica == null) {
            return false;
        }

        AuditFinding previo = evaluarReserva(canonica, bs);
        int scorePrevio = previo != null ? previo.getPuntuacionSospecha() : 0;
        String nickCliente = canonica.getCliente() != null ? canonica.getCliente().getNick() : "-";
        String nombreLocal = canonica.getLocal() instanceof Local ? ((Local) canonica.getLocal()).getNombre() : "-";
        String descObjetivo = "Reserva de '" + nickCliente
                + "' en '" + nombreLocal
                + "' (" + canonica.getFecha() + " " + canonica.getHora() + ")";

        if (confirmarAnomalia) {
            boolean eliminada = bs.eliminarReserva(canonica);
            if (eliminada) {
                falsosPositivosReservas.remove(construirClaveReserva(canonica));
                String justificacion = (motivo != null && !motivo.trim().isEmpty())
                        ? motivo.trim()
                        : "Anomalía de reserva confirmada por supervisor tras análisis de evidencias.";
                historialAuditoria.add(new AuditDecisionRecord(
                        LocalDateTime.now(),
                        operador,
                        "CONFIRMAR_ANOMALIA_RESERVA",
                        descObjetivo,
                        scorePrevio,
                        justificacion));
            }
            return eliminada;
        } else {
            falsosPositivosReservas.add(construirClaveReserva(canonica));
            String justificacion = (motivo != null && !motivo.trim().isEmpty())
                    ? motivo.trim()
                    : "Reserva validada como legítima por supervisor (falso positivo).";
            historialAuditoria.add(new AuditDecisionRecord(
                    LocalDateTime.now(),
                    operador,
                    "DESCARTAR_FALSO_POSITIVO",
                    descObjetivo,
                    scorePrevio,
                    justificacion));
            return true;
        }
    }

    /**
     * Registra un evento administrativo genérico en el historial de auditoría.
     *
     * @param operador  Identificador del operador o módulo.
     * @param accion    Código de la acción ejecutada.
     * @param objetivo  Resumen del recurso afectado.
     * @param score     Puntuación asociada (si aplica).
     * @param motivo    Descripción o motivo del evento.
     */
    public synchronized void registrarEvento(
            String operador, String accion, String objetivo, int score, String motivo) {
        historialAuditoria.add(new AuditDecisionRecord(
                LocalDateTime.now(), operador, accion, objetivo, score, motivo));
    }

    /**
     * Devuelve el historial completo de decisiones de auditoría ordenado del más reciente al más antiguo.
     *
     * @return Lista inmodificable de registros de auditoría.
     */
    public synchronized List<AuditDecisionRecord> getHistorialAuditoria() {
        List<AuditDecisionRecord> copia = new ArrayList<>(historialAuditoria);
        Collections.reverse(copia);
        return Collections.unmodifiableList(copia);
    }

    /**
     * Reinicia el estado de retroalimentación (falsos positivos) y el historial de auditoría,
     * útil cuando se carga un nuevo fichero XML o escenario en modo local.
     */
    public synchronized void reiniciarEstadoSupervision() {
        falsosPositivosVerificados.clear();
        falsosPositivosReservas.clear();
        historialAuditoria.clear();
    }

    private static Review localizarReviewCanonica(BusinessSystem bs, Review objetivo) {
        for (Review r : bs.obtenerTodasLasReviews()) {
            if (r.equals(objetivo)) {
                return r;
            }
        }
        return null;
    }

    private static Reserva localizarReservaCanonica(BusinessSystem bs, Reserva objetivo) {
        for (Reserva r : bs.obtenerTodasLasReservas()) {
            if (r.equals(objetivo)) {
                return r;
            }
        }
        return null;
    }

    private static String construirClaveReview(Review r) {
        String nick = r.getCliente() != null ? r.getCliente().getNick() : "";
        String dir = (r.getLocal() != null && r.getLocal().getDireccion() != null)
                ? r.getLocal().getDireccion().toString()
                : "";
        String fecha = r.getFechaVisita() != null ? r.getFechaVisita().toString() : "";
        return (nick + "|" + dir + "|" + fecha).toLowerCase(Locale.ROOT);
    }

    private static String construirClaveReserva(Reserva r) {
        String nick = r.getCliente() != null ? r.getCliente().getNick() : "";
        String dir = (r.getLocal() instanceof Local && ((Local) r.getLocal()).getDireccion() != null)
                ? ((Local) r.getLocal()).getDireccion().toString()
                : (r.getLocal() != null ? r.getLocal().toString() : "");
        String fecha = r.getFecha() != null ? r.getFecha().toString() : "";
        String hora = r.getHora() != null ? r.getHora().toString() : "";
        return (nick + "|" + dir + "|" + fecha + "|" + hora).toLowerCase(Locale.ROOT);
    }

    private void inicializarReglasPorDefecto() {
        // Regla R01: Cuenta sintética / review falsa inyectada (p. ej. AdminGateway.insertaReviewFalsa)
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R01_CUENTA_SINTETICA";
            }

            @Override
            public String getNombre() {
                return "Patrón de cuenta sintética o plantilla automatizada";
            }

            @Override
            public int getPesoMaximo() {
                return 60;
            }

            @Override
            public AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
                String nick = review.getCliente() != null && review.getCliente().getNick() != null
                        ? review.getCliente().getNick().toLowerCase(Locale.ROOT)
                        : "";
                String comentario = review.getComentario() != null
                        ? review.getComentario().toLowerCase(Locale.ROOT)
                        : "";
                boolean patronNick = nick.startsWith("fakeuser_")
                        || nick.startsWith("bot_")
                        || nick.startsWith("spam_");
                boolean patronPlantilla = comentario.contains("generada por administrador")
                        || comentario.contains("review falsa");
                if (patronNick || patronPlantilla) {
                    String detalle = patronNick && patronPlantilla
                            ? "El nick '" + review.getCliente().getNick() + "' y el texto plantilla coinciden con inyección artificial."
                            : (patronNick
                            ? "El nick '" + review.getCliente().getNick() + "' coincide con patrón de cuenta sintética/bot."
                            : "El comentario coincide con una plantilla automatizada conocida.");
                    return new AuditRuleResult(getCodigo(), getNombre(), getPesoMaximo(), detalle);
                }
                return null;
            }
        });

        // Regla R02: Ráfaga de actividad el mismo día (review bombing / astroturfing)
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R02_RAFAGA_ACTIVIDAD";
            }

            @Override
            public String getNombre() {
                return "Ráfaga de múltiples reviews en la misma fecha";
            }

            @Override
            public int getPesoMaximo() {
                return 30;
            }

            @Override
            public AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
                if (review.getCliente() == null || review.getFechaGeneracion() == null) {
                    return null;
                }
                Set<Local> localesMismoDia = new HashSet<>();
                for (Review otra : bs.obtenerTodasLasReviews()) {
                    if (otra.getCliente() != null
                            && otra.getCliente().equals(review.getCliente())
                            && review.getFechaGeneracion().equals(otra.getFechaGeneracion())
                            && otra.getLocal() != null) {
                        localesMismoDia.add(otra.getLocal());
                    }
                }
                if (localesMismoDia.size() >= 3) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            "El cliente '" + review.getCliente().getNick() + "' publicó valoraciones en "
                                    + localesMismoDia.size() + " locales distintos el día "
                                    + review.getFechaGeneracion() + ".");
                }
                return null;
            }
        });

        // Regla R03: Polarización extrema respecto a la media histórica del local
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R03_POLARIZACION_EXTREMA";
            }

            @Override
            public String getNombre() {
                return "Polarización extrema frente al consenso del local";
            }

            @Override
            public int getPesoMaximo() {
                return 25;
            }

            @Override
            public AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
                int val = review.getValoracion();
                if (val != 0 && val != 5) {
                    return null;
                }
                Review[] reviewsLocal = bs.verReviews(review.getLocal());
                if (reviewsLocal == null || reviewsLocal.length < 3) {
                    return null;
                }
                float sumaOtros = 0f;
                int cuentaOtros = 0;
                for (Review otra : reviewsLocal) {
                    if (!otra.equals(review)) {
                        sumaOtros += otra.getValoracion();
                        cuentaOtros++;
                    }
                }
                if (cuentaOtros < 2) {
                    return null;
                }
                float mediaOtros = sumaOtros / cuentaOtros;
                float desviacion = Math.abs(val - mediaOtros);
                if (desviacion >= 2.4f) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            String.format(Locale.US,
                                    "Valoración extrema (%d★) desviada %.2f puntos respecto a la media del resto (%.2f★).",
                                    val, desviacion, mediaOtros));
                }
                return null;
            }
        });

        // Regla R04: Anomalía temporal entre fecha de visita y fecha de publicación
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R04_ANOMALIA_TEMPORAL";
            }

            @Override
            public String getNombre() {
                return "Incoherencia o desfase temporal visita-publicación";
            }

            @Override
            public int getPesoMaximo() {
                return 25;
            }

            @Override
            public AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
                LocalDate visita = review.getFechaVisita();
                LocalDate generacion = review.getFechaGeneracion();
                if (visita == null || generacion == null) {
                    return null;
                }
                if (generacion.isBefore(visita)) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            "La fecha de publicación (" + generacion + ") es anterior a la fecha de visita (" + visita + ").");
                }
                long dias = ChronoUnit.DAYS.between(visita, generacion);
                if (dias > 90) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            "Desfase excesivo de " + dias + " días entre la visita (" + visita
                                    + ") y la publicación (" + generacion + ").");
                }
                return null;
            }
        });

        // Regla R05: Perfil monótono extremo con comentario vacío o irrelevante
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R05_PERFIL_EXTREMO_SIN_DETALLE";
            }

            @Override
            public String getNombre() {
                return "Historial monótono extremo con texto insuficiente";
            }

            @Override
            public int getPesoMaximo() {
                return 20;
            }

            @Override
            public AuditRuleResult evaluarReview(Review review, BusinessSystem bs) {
                Cliente cliente = review.getCliente();
                if (cliente == null) {
                    return null;
                }
                String comentario = review.getComentario() != null ? review.getComentario().trim() : "";
                if (comentario.length() >= 8) {
                    return null;
                }
                int totalCliente = 0;
                int extremas = 0;
                for (Review otra : bs.obtenerTodasLasReviews()) {
                    if (cliente.equals(otra.getCliente())) {
                        totalCliente++;
                        if (otra.getValoracion() == 0 || otra.getValoracion() == 5) {
                            extremas++;
                        }
                    }
                }
                if (totalCliente >= 2 && extremas == totalCliente) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            "El usuario '" + cliente.getNick() + "' solo emite puntuaciones extremas (0★ o 5★ en "
                                    + totalCliente + " reviews) y aporta un comentario casi vacío.");
                }
                return null;
            }
        });

        // Regla R06: Acaparamiento o solapamiento conflictivo de reservas
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R06_RESERVAS_CONFLICTIVAS";
            }

            @Override
            public String getNombre() {
                return "Solapamiento horario o geográfico de reservas";
            }

            @Override
            public int getPesoMaximo() {
                return 50;
            }

            @Override
            public AuditRuleResult evaluarReserva(Reserva reserva, BusinessSystem bs) {
                if (reserva.getCliente() == null || reserva.getFecha() == null || reserva.getHora() == null
                        || !(reserva.getLocal() instanceof Local)) {
                    return null;
                }
                Local localActual = (Local) reserva.getLocal();
                String ciudadActual = localActual.getDireccion() != null
                        ? localActual.getDireccion().getLocalidad()
                        : "";
                for (Reserva otra : bs.obtenerTodasLasReservas()) {
                    if (otra == reserva || otra.equals(reserva)) {
                        continue;
                    }
                    if (!reserva.getCliente().equals(otra.getCliente())
                            || !reserva.getFecha().equals(otra.getFecha())
                            || !(otra.getLocal() instanceof Local)) {
                        continue;
                    }
                    Local otroLocal = (Local) otra.getLocal();
                    if (localActual.equals(otroLocal)) {
                        continue;
                    }
                    String otraCiudad = otroLocal.getDireccion() != null
                            ? otroLocal.getDireccion().getLocalidad()
                            : "";
                    long minutos = Math.abs(Duration.between(reserva.getHora(), otra.getHora()).toMinutes());
                    if (!ciudadActual.equalsIgnoreCase(otraCiudad) && minutos <= 180) {
                        return new AuditRuleResult(
                                getCodigo(),
                                getNombre(),
                                getPesoMaximo(),
                                "Reserva en " + ciudadActual + " (" + reserva.getHora() + ") incompatible con otra en "
                                        + otraCiudad + " (" + otra.getHora() + ") el mismo día " + reserva.getFecha() + ".");
                    }
                    if (minutos < 90) {
                        return new AuditRuleResult(
                                getCodigo(),
                                getNombre(),
                                getPesoMaximo(),
                                "Solapamiento horario (" + minutos + " min) con reserva simultánea en '"
                                        + otroLocal.getNombre() + "' el día " + reserva.getFecha() + ".");
                    }
                }
                return null;
            }
        });

        // Regla R07: Descuento atípico elevado en cliente sin historial previo
        baseConocimiento.add(new AuditRule() {
            @Override
            public String getCodigo() {
                return "R07_DESCUENTO_ANOMALO";
            }

            @Override
            public String getNombre() {
                return "Descuento promocional elevado sin historial de cliente";
            }

            @Override
            public int getPesoMaximo() {
                return 25;
            }

            @Override
            public AuditRuleResult evaluarReserva(Reserva reserva, BusinessSystem bs) {
                if (reserva.getCliente() == null || reserva.getDescuento() < 50f) {
                    return null;
                }
                int reviewsPrevias = 0;
                for (Review r : bs.obtenerTodasLasReviews()) {
                    if (reserva.getCliente().equals(r.getCliente())) {
                        reviewsPrevias++;
                    }
                }
                if (reviewsPrevias == 0) {
                    return new AuditRuleResult(
                            getCodigo(),
                            getNombre(),
                            getPesoMaximo(),
                            String.format(Locale.US,
                                    "Descuento atípico del %.1f%% aplicado al cliente '%s' sin actividad previa verificada.",
                                    reserva.getDescuento(), reserva.getCliente().getNick()));
                }
                return null;
            }
        });
    }
}
