package GSILabs.intelligence;

import GSILabs.BModel.Bar;
import GSILabs.BModel.Cliente;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Local;
import GSILabs.BModel.Pub;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Reservable;
import GSILabs.BModel.Restaurante;
import GSILabs.BModel.Review;
import GSILabs.BModel.Usuario;
import GSILabs.BSystem.BusinessSystem;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Motor analítico de Business Intelligence (BI), OLAP y Soporte a la Decisión (DSS / EIS)
 * para el sistema de información (Tema 1.b y Tema 4.b).
 *
 * <p>Transforma los datos transaccionales de {@link BusinessSystem} en indicadores ejecutivos,
 * rankings Bayesianos resistentes a pocos votos, cubos multidimensionales por geografía y
 * cohorte demográfica, evaluación de calidad de datos (en coordinación con {@link ExpertAuditEngine})
 * y consejos proactivos de gestión.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class BusinessIntelligenceService {

    private static final float PRIOR_BAYESIANO_M = 2.0f;
    private static final DateTimeFormatter MES_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /**
     * Constructor por defecto del servicio de Business Intelligence.
     */
    public BusinessIntelligenceService() {
    }

    /**
     * Genera la instantánea ejecutiva completa del sistema de información.
     *
     * @param bs          Sistema de negocio fuente.
     * @param auditEngine Motor experto antifraude para evaluar la veracidad de los datos.
     * @param recEngine   Motor de recomendación para calcular el indicador offline RMSE.
     * @return Instantánea {@link BIDashboardSnapshot} lista para visualización o transmisión RMI.
     */
    public BIDashboardSnapshot generarSnapshot(
            BusinessSystem bs,
            ExpertAuditEngine auditEngine,
            RecommendationEngine recEngine) {
        if (bs == null) {
            return new BIDashboardSnapshot(
                    0, 0, 0, 0, 0, 0, 0, 0f, 0f, 0f, 100f, 0f, 0, 0,
                    new int[6], new LinkedHashMap<>(), new ArrayList<>(),
                    new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }

        Usuario[] usuarios = bs.obtenerTodosLosUsuarios();
        Local[] locales = bs.obtenerTodosLosLocales();
        Review[] reviews = bs.obtenerTodasLasReviews();
        Reserva[] reservas = bs.obtenerTodasLasReservas();

        int numClientes = 0;
        int numDuenos = 0;
        for (Usuario u : usuarios) {
            if (u instanceof Cliente) {
                numClientes++;
            } else if (u instanceof Dueño) {
                numDuenos++;
            }
        }

        // Auditoría del sistema experto para medir veracidad y descontar fraude
        List<AuditFinding> hallazgos = auditEngine != null
                ? auditEngine.auditarSistema(bs)
                : new ArrayList<>();
        Set<Review> reviewsSospechosas = new HashSet<>();
        Map<Local, Integer> alertasPorLocal = new HashMap<>();
        int alertasActivas = 0;
        int alertasCriticas = 0;

        for (AuditFinding f : hallazgos) {
            if (!f.isVerificadaLegitima() && f.getPuntuacionSospecha() >= AuditAlertLevel.ALTO.getUmbralMinimo()) {
                alertasActivas++;
                if (f.getNivel() == AuditAlertLevel.CRITICO) {
                    alertasCriticas++;
                }
                if (f.getReview() != null) {
                    reviewsSospechosas.add(f.getReview());
                    Local loc = f.getReview().getLocal();
                    if (loc != null) {
                        alertasPorLocal.merge(loc, 1, Integer::sum);
                    }
                } else if (f.getReserva() != null && f.getReserva().getLocal() instanceof Local) {
                    alertasPorLocal.merge((Local) f.getReserva().getLocal(), 1, Integer::sum);
                }
            }
        }

        // KPIs globales de reviews, contestaciones, estrellas y actividad mensual
        int[] distribucionEstrellas = new int[6];
        Map<String, Integer> actividadMensual = new TreeMap<>();
        float sumaBruta = 0f;
        float sumaLimpia = 0f;
        int cuentaLimpia = 0;
        int totalContestaciones = 0;

        for (Review r : reviews) {
            int val = r.getValoracion();
            if (val >= 0 && val <= 5) {
                distribucionEstrellas[val]++;
            }
            sumaBruta += val;
            if (!reviewsSospechosas.contains(r)) {
                sumaLimpia += val;
                cuentaLimpia++;
            }
            if (bs.tieneContestacion(r)) {
                totalContestaciones++;
            }
            LocalDate fechaEvento = r.getFechaGeneracion() != null ? r.getFechaGeneracion() : r.getFechaVisita();
            if (fechaEvento != null) {
                actividadMensual.merge(fechaEvento.format(MES_FORMATTER), 1, Integer::sum);
            }
        }
        for (Reserva res : reservas) {
            if (res.getFecha() != null) {
                actividadMensual.merge(res.getFecha().format(MES_FORMATTER), 1, Integer::sum);
            }
        }

        float mediaBrutaGlobal = reviews.length > 0 ? (sumaBruta / reviews.length) : 0f;
        float mediaLimpiaGlobal = cuentaLimpia > 0 ? (sumaLimpia / cuentaLimpia) : mediaBrutaGlobal;
        float tasaRespuestaGlobal = reviews.length > 0 ? (100f * totalContestaciones / reviews.length) : 0f;
        int totalRegistrosAuditables = reviews.length + reservas.length;
        float indiceVeracidad = totalRegistrosAuditables > 0
                ? Math.max(0f, 100f * (totalRegistrosAuditables - alertasActivas) / totalRegistrosAuditables)
                : 100f;
        float rmse = recEngine != null ? recEngine.evaluarRMSELeaveOneOut(bs, reviewsSospechosas) : 0f;

        // Ranking analítico de locales (media bruta, media limpia, media Bayesiana)
        List<LocalKPISummary> rankingLocales = construirRankingLocales(
                bs, locales, reviewsSospechosas, alertasPorLocal,
                mediaLimpiaGlobal > 0f ? mediaLimpiaGlobal : 3.5f);

        // Cubo OLAP por ciudad
        List<CityOLAPSlice> cuboCiudades = construirCuboCiudades(locales, rankingLocales);

        // Cubo OLAP por cohorte de edad
        List<CohortAnalyticsSlice> cuboCohortes = construirCuboCohortes(usuarios, reviews, reviewsSospechosas);

        // Consejos proactivos de negocio (Tema 4.b: la BI debe aconsejar además de informar)
        List<String> insights = generarInsightsProactivos(
                rankingLocales, cuboCiudades, cuboCohortes,
                tasaRespuestaGlobal, indiceVeracidad, alertasActivas, alertasCriticas, rmse);

        return new BIDashboardSnapshot(
                usuarios.length,
                numClientes,
                numDuenos,
                locales.length,
                reviews.length,
                totalContestaciones,
                reservas.length,
                mediaBrutaGlobal,
                mediaLimpiaGlobal,
                tasaRespuestaGlobal,
                indiceVeracidad,
                rmse,
                alertasActivas,
                alertasCriticas,
                distribucionEstrellas,
                actividadMensual,
                rankingLocales,
                cuboCiudades,
                cuboCohortes,
                insights);
    }

    private List<LocalKPISummary> construirRankingLocales(
            BusinessSystem bs,
            Local[] locales,
            Set<Review> reviewsSospechosas,
            Map<Local, Integer> alertasPorLocal,
            float priorC) {
        List<LocalKPISummary> lista = new ArrayList<>();
        for (Local local : locales) {
            Review[] revsLocal = bs.verReviews(local);
            int numRevs = revsLocal != null ? revsLocal.length : 0;
            float sumaBruta = 0f;
            float sumaLimpia = 0f;
            int cuentaLimpia = 0;
            int contestadas = 0;

            if (revsLocal != null) {
                for (Review r : revsLocal) {
                    sumaBruta += r.getValoracion();
                    if (!reviewsSospechosas.contains(r)) {
                        sumaLimpia += r.getValoracion();
                        cuentaLimpia++;
                    }
                    if (bs.tieneContestacion(r)) {
                        contestadas++;
                    }
                }
            }

            float mediaBruta = numRevs > 0 ? (sumaBruta / numRevs) : 0f;
            float mediaLimpia = cuentaLimpia > 0 ? (sumaLimpia / cuentaLimpia) : 0f;
            float bayesiana = cuentaLimpia > 0
                    ? ((cuentaLimpia * mediaLimpia) + (PRIOR_BAYESIANO_M * priorC)) / (cuentaLimpia + PRIOR_BAYESIANO_M)
                    : (numRevs > 0 ? ((numRevs * mediaBruta) + (PRIOR_BAYESIANO_M * priorC)) / (numRevs + PRIOR_BAYESIANO_M) : 0f);
            float tasaResp = numRevs > 0 ? (100f * contestadas / numRevs) : 0f;

            int numReservas = 0;
            if (local instanceof Reservable) {
                Reserva[] resLocal = bs.obtenerReservas((Reservable) local);
                numReservas = resLocal != null ? resLocal.length : 0;
            }

            String ciudad = local.getDireccion() != null ? local.getDireccion().getLocalidad() : "";
            String provincia = local.getDireccion() != null ? local.getDireccion().getProvincia() : "";
            int alertas = alertasPorLocal.getOrDefault(local, 0);

            lista.add(new LocalKPISummary(
                    local,
                    obtenerTipo(local),
                    ciudad,
                    provincia,
                    numRevs,
                    cuentaLimpia,
                    mediaBruta,
                    mediaLimpia,
                    bayesiana,
                    tasaResp,
                    numReservas,
                    alertas));
        }

        lista.sort(Comparator
                .comparing(LocalKPISummary::getMediaBayesiana).reversed()
                .thenComparing(LocalKPISummary::getNumReviews, Comparator.reverseOrder())
                .thenComparing(k -> k.getLocal().getNombre()));
        return lista;
    }

    private List<CityOLAPSlice> construirCuboCiudades(Local[] locales, List<LocalKPISummary> rankingLocales) {
        Map<String, List<LocalKPISummary>> porCiudad = new LinkedHashMap<>();
        for (LocalKPISummary kpi : rankingLocales) {
            String key = (kpi.getCiudad() + "|" + kpi.getProvincia()).toLowerCase(Locale.ROOT);
            porCiudad.computeIfAbsent(key, k -> new ArrayList<>()).add(kpi);
        }

        List<CityOLAPSlice> slices = new ArrayList<>();
        for (List<LocalKPISummary> grupo : porCiudad.values()) {
            if (grupo.isEmpty()) {
                continue;
            }
            String ciudad = grupo.get(0).getCiudad();
            String provincia = grupo.get(0).getProvincia();
            int bares = 0;
            int restaurantes = 0;
            int pubs = 0;
            int totalReviews = 0;
            int totalReservas = 0;
            float sumaPonderada = 0f;
            int pesoReviews = 0;
            LocalKPISummary lider = null;

            for (LocalKPISummary k : grupo) {
                if (k.getLocal() instanceof Bar) {
                    bares++;
                } else if (k.getLocal() instanceof Restaurante) {
                    restaurantes++;
                } else if (k.getLocal() instanceof Pub) {
                    pubs++;
                }
                totalReviews += k.getNumReviews();
                totalReservas += k.getNumReservas();
                if (k.getNumReviewsLimpias() > 0) {
                    sumaPonderada += k.getMediaLimpia() * k.getNumReviewsLimpias();
                    pesoReviews += k.getNumReviewsLimpias();
                } else if (k.getNumReviews() > 0) {
                    sumaPonderada += k.getMediaBruta() * k.getNumReviews();
                    pesoReviews += k.getNumReviews();
                }
                if (lider == null || k.getMediaBayesiana() > lider.getMediaBayesiana()) {
                    lider = k;
                }
            }

            float mediaCiudad = pesoReviews > 0 ? (sumaPonderada / pesoReviews) : 0f;
            slices.add(new CityOLAPSlice(
                    ciudad,
                    provincia,
                    grupo.size(),
                    bares,
                    restaurantes,
                    pubs,
                    totalReviews,
                    mediaCiudad,
                    totalReservas,
                    lider != null ? lider.getLocal().getNombre() : "-"));
        }

        slices.sort(Comparator
                .comparingInt(CityOLAPSlice::getTotalLocales).reversed()
                .thenComparing(CityOLAPSlice::getCiudad));
        return slices;
    }

    private List<CohortAnalyticsSlice> construirCuboCohortes(
            Usuario[] usuarios,
            Review[] reviews,
            Set<Review> reviewsSospechosas) {
        String[] etiquetas = {
            "Jóvenes (14-24)",
            "Adultos Jóvenes (25-39)",
            "Adultos (40-59)",
            "Sénior (60+)"
        };
        int[] mins = {14, 25, 40, 60};
        int[] maxs = {24, 39, 59, 120};
        LocalDate hoy = LocalDate.now();

        List<CohortAnalyticsSlice> slices = new ArrayList<>();
        for (int i = 0; i < etiquetas.length; i++) {
            int min = mins[i];
            int max = maxs[i];
            int clientesCohorte = 0;
            for (Usuario u : usuarios) {
                if (u instanceof Cliente && u.getFechaNacimiento() != null) {
                    int edad = Period.between(u.getFechaNacimiento(), hoy).getYears();
                    if (edad >= min && edad <= max) {
                        clientesCohorte++;
                    }
                }
            }

            int revsCohorte = 0;
            float suma = 0f;
            Map<String, Integer> freqCat = new HashMap<>();
            for (Review r : reviews) {
                if (reviewsSospechosas.contains(r) || r.getCliente() == null || r.getCliente().getFechaNacimiento() == null) {
                    continue;
                }
                LocalDate fechaRef = r.getFechaGeneracion() != null ? r.getFechaGeneracion() : hoy;
                int edadEnReview = Period.between(r.getCliente().getFechaNacimiento(), fechaRef).getYears();
                if (edadEnReview >= min && edadEnReview <= max) {
                    revsCohorte++;
                    suma += r.getValoracion();
                    freqCat.merge(obtenerTipo(r.getLocal()), 1, Integer::sum);
                }
            }

            String catTop = "-";
            int maxFreq = 0;
            for (Map.Entry<String, Integer> e : freqCat.entrySet()) {
                if (e.getValue() > maxFreq) {
                    maxFreq = e.getValue();
                    catTop = e.getKey();
                }
            }
            float media = revsCohorte > 0 ? (suma / revsCohorte) : 0f;
            slices.add(new CohortAnalyticsSlice(etiquetas[i], min, max, clientesCohorte, revsCohorte, media, catTop));
        }
        return slices;
    }

    private List<String> generarInsightsProactivos(
            List<LocalKPISummary> ranking,
            List<CityOLAPSlice> ciudades,
            List<CohortAnalyticsSlice> cohortes,
            float tasaRespuesta,
            float veracidad,
            int alertasActivas,
            int alertasCriticas,
            float rmse) {
        List<String> insights = new ArrayList<>();

        if (alertasActivas > 0) {
            insights.add(String.format(Locale.US,
                    "[Gobernanza] El Sistema Experto detecta %d alerta(s) activa(s) (%d crítica/s). "
                            + "Veracidad actual del dato: %.1f%%. Revisar pestaña 'Auditoría SE'.",
                    alertasActivas, alertasCriticas, veracidad));
        } else {
            insights.add(String.format(Locale.US,
                    "[Gobernanza] Excelente calidad de datos (veracidad %.1f%%): no existen alertas activas de fraude.",
                    veracidad));
        }

        if (!ranking.isEmpty()) {
            LocalKPISummary top = ranking.get(0);
            insights.add(String.format(Locale.US,
                    "[Liderazgo] '%s' (%s) lidera el ranking Bayesiano con %.2f★ limpias sobre %d valoración(es).",
                    top.getLocal().getNombre(), top.getCiudad(), top.getMediaBayesiana(), top.getNumReviews()));

            for (LocalKPISummary k : ranking) {
                if (k.getAlertasFraude() > 0 && Math.abs(k.getMediaBruta() - k.getMediaLimpia()) >= 0.4f) {
                    insights.add(String.format(Locale.US,
                            "[Distorsión] En '%s' el fraude distorsiona la media (Bruta %.2f★ vs. Limpia %.2f★).",
                            k.getLocal().getNombre(), k.getMediaBruta(), k.getMediaLimpia()));
                    break;
                }
            }
        }

        if (tasaRespuesta < 45f) {
            insights.add(String.format(Locale.US,
                    "[CRM Propietarios] La tasa global de contestación de dueños es baja (%.1f%%). "
                            + "Fomentar respuestas desde el Portal Propietario mejora la fidelización.",
                    tasaRespuesta));
        } else {
            insights.add(String.format(Locale.US,
                    "[CRM Propietarios] Buena atención al cliente: %.1f%% de las opiniones cuentan con respuesta oficial.",
                    tasaRespuesta));
        }

        if (!ciudades.isEmpty()) {
            CityOLAPSlice topCiudad = ciudades.get(0);
            insights.add(String.format(Locale.US,
                    "[Expansión OLAP] %s concentra %d local(es) y %d review(s) (media %.2f★); referente local: '%s'.",
                    topCiudad.getCiudad(), topCiudad.getTotalLocales(), topCiudad.getTotalReviews(),
                    topCiudad.getValoracionMedia(), topCiudad.getMejorLocalNombre()));
        }

        CohortAnalyticsSlice cohorteActiva = null;
        for (CohortAnalyticsSlice c : cohortes) {
            if (cohorteActiva == null || c.getNumReviews() > cohorteActiva.getNumReviews()) {
                cohorteActiva = c;
            }
        }
        if (cohorteActiva != null && cohorteActiva.getNumReviews() > 0) {
            insights.add(String.format(Locale.US,
                    "[Demografía] El segmento más activo es '%s' (%d reviews, media %.2f★, preferencia: %s). "
                            + "RMSE actual del recomendador híbrido: %.2f.",
                    cohorteActiva.getEtiquetaCohorte(), cohorteActiva.getNumReviews(),
                    cohorteActiva.getValoracionMedia(), cohorteActiva.getCategoriaPreferida(), rmse));
        }

        return insights;
    }

    private static String obtenerTipo(Local l) {
        if (l instanceof Bar) {
            return "Bar";
        }
        if (l instanceof Restaurante) {
            return "Restaurante";
        }
        if (l instanceof Pub) {
            return "Pub";
        }
        return "Local";
    }
}
