package GSILabs.intelligence;

import GSILabs.BModel.Bar;
import GSILabs.BModel.Cliente;
import GSILabs.BModel.Local;
import GSILabs.BModel.Pub;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Restaurante;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Sistema de Recomendación Híbrido para clientes del sistema de ocio (Tema 4.a,
 * diapositivas 45–62). Combina tres señales complementarias sin librerías externas:
 * <ol>
 *   <li><b>Filtrado colaborativo usuario-usuario</b> mediante similitud coseno centrada
 *       en la media sobre valoraciones comunes entre clientes.</li>
 *   <li><b>Filtrado basado en contenido y reservas</b> analizando preferencias de tipología
 *       ({@link Bar}, {@link Restaurante}, {@link Pub}), especialidades, precio estimado y ciudad.</li>
 *   <li><b>Afinidad demográfica por cohorte de edad y media ponderada Bayesiana</b>, que
 *       resuelve de forma robusta el problema de arranque en frío (<i>cold-start</i>).</li>
 * </ol>
 *
 * <p>Opcionalmente se integra con {@link ExpertAuditEngine} para excluir reviews sospechosas
 * (escudo de calidad de datos, Tema 4.b) e incluye evaluación offline <i>Leave-One-Out</i>
 * mediante RMSE (inspirada en el <i>Netflix Prize</i> visto en teoría).
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class RecommendationEngine {

    private static final float PRIOR_BAYESIANO_M = 2.0f;
    private static final float MEDIA_POR_DEFECTO = 3.5f;

    /**
     * Constructor por defecto del motor de recomendación híbrido.
     */
    public RecommendationEngine() {
    }

    /**
     * Genera una lista ordenada de recomendaciones personalizadas para un cliente,
     * excluyendo los locales que ya haya valorado.
     *
     * @param bs                Sistema de negocio fuente de datos.
     * @param cliente           Cliente objetivo de la recomendación.
     * @param ciudadFiltro      Nombre opcional de ciudad para restringir candidatos ({@code null} o vacío para todas).
     * @param maxResultados     Número máximo de recomendaciones a devolver (si es {@code <= 0}, devuelve lista vacía).
     * @param reviewsExcluidas  Conjunto opcional de reviews sospechosas a ignorar (escudo antifraude).
     * @return Lista de {@link RecommendationItem} ordenada descendentemente por puntuación predicha y confianza.
     */
    public List<RecommendationItem> recomendar(
            BusinessSystem bs,
            Cliente cliente,
            String ciudadFiltro,
            int maxResultados,
            Set<Review> reviewsExcluidas) {
        if (bs == null || cliente == null || maxResultados <= 0) {
            return Collections.emptyList();
        }
        Set<Review> excluidas = reviewsExcluidas != null ? reviewsExcluidas : Collections.emptySet();
        List<Review> reviewsValidas = filtrarReviewsValidas(bs, excluidas);
        Map<Cliente, Map<Local, Float>> matrizRatings = construirMatrizRatings(reviewsValidas);
        Map<Local, Float> historialCliente = matrizRatings.getOrDefault(cliente, Collections.emptyMap());
        float mediaGlobal = calcularMediaGlobal(reviewsValidas);

        // Construir perfil de contenido a partir de reviews positivas (>=4) y reservas del cliente
        PerfilContenido perfil = construirPerfilContenido(bs, cliente, historialCliente);
        String ciudadNorm = (ciudadFiltro != null && !ciudadFiltro.trim().isEmpty())
                ? ciudadFiltro.trim()
                : null;

        List<RecommendationItem> recomendaciones = new ArrayList<>();
        for (Local candidato : bs.obtenerTodosLosLocales()) {
            if (historialCliente.containsKey(candidato)) {
                continue;
            }
            if (ciudadNorm != null) {
                String loc = candidato.getDireccion() != null ? candidato.getDireccion().getLocalidad() : null;
                if (loc == null || !ciudadNorm.equalsIgnoreCase(loc.trim())) {
                    continue;
                }
            }
            RecommendationItem item = predecirParaLocal(
                    bs, cliente, candidato, reviewsValidas, matrizRatings, perfil, mediaGlobal);
            recomendaciones.add(item);
        }

        recomendaciones.sort(Comparator
                .comparing(RecommendationItem::getPuntuacionPredicha).reversed()
                .thenComparing(RecommendationItem::getConfianza, Comparator.reverseOrder())
                .thenComparing(r -> r.getLocal().getNombre()));

        if (recomendaciones.size() > maxResultados) {
            return new ArrayList<>(recomendaciones.subList(0, maxResultados));
        }
        return recomendaciones;
    }

    /**
     * Evalúa la precisión predictiva del motor híbrido mediante validación cruzada
     * <i>Leave-One-Out</i> (RMSE: raíz del error cuadrático medio) sobre las reviews
     * legítimas registradas en el sistema.
     *
     * @param bs               Sistema de negocio a evaluar.
     * @param reviewsExcluidas Reviews sospechosas excluidas de la evaluación.
     * @return Valor RMSE en {@code [0, 5]}, o {@code 0f} si no hay reviews evaluables.
     */
    public float evaluarRMSELeaveOneOut(BusinessSystem bs, Set<Review> reviewsExcluidas) {
        if (bs == null) {
            return 0f;
        }
        Set<Review> excluidas = reviewsExcluidas != null ? reviewsExcluidas : Collections.emptySet();
        List<Review> todasValidas = filtrarReviewsValidas(bs, excluidas);
        if (todasValidas.isEmpty()) {
            return 0f;
        }

        double sumaErroresCuadrados = 0.0;
        int evaluadas = 0;

        for (int i = 0; i < todasValidas.size(); i++) {
            Review objetivo = todasValidas.get(i);
            List<Review> entrenamiento = new ArrayList<>(todasValidas.size() - 1);
            for (int j = 0; j < todasValidas.size(); j++) {
                if (j != i) {
                    entrenamiento.add(todasValidas.get(j));
                }
            }
            Map<Cliente, Map<Local, Float>> matriz = construirMatrizRatings(entrenamiento);
            float mediaGlobal = calcularMediaGlobal(entrenamiento);
            Map<Local, Float> histUsuario = matriz.getOrDefault(objetivo.getCliente(), Collections.emptyMap());
            PerfilContenido perfil = construirPerfilContenido(bs, objetivo.getCliente(), histUsuario);

            RecommendationItem pred = predecirParaLocal(
                    bs,
                    objetivo.getCliente(),
                    objetivo.getLocal(),
                    entrenamiento,
                    matriz,
                    perfil,
                    mediaGlobal);
            double error = objetivo.getValoracion() - pred.getPuntuacionPredicha();
            sumaErroresCuadrados += error * error;
            evaluadas++;
        }

        if (evaluadas == 0) {
            return 0f;
        }
        return (float) Math.sqrt(sumaErroresCuadrados / evaluadas);
    }

    private RecommendationItem predecirParaLocal(
            BusinessSystem bs,
            Cliente cliente,
            Local candidato,
            List<Review> reviewsValidas,
            Map<Cliente, Map<Local, Float>> matrizRatings,
            PerfilContenido perfil,
            float mediaGlobal) {

        // 1. Señal Colaborativa (similitud coseno centrada en la media)
        ResultadoColaborativo colab = calcularSenalColaborativa(cliente, candidato, matrizRatings);

        // 2. Señal de Contenido (tipología, especialidades, precio y ciudad)
        ResultadoContenido cont = calcularSenalContenido(candidato, perfil);

        // 3. Señal Demográfica por Cohorte de Edad + Popularidad Bayesiana
        ResultadoDemografico demo = calcularSenalDemograficaYBayesiana(cliente, candidato, reviewsValidas, mediaGlobal);

        // Combinación adaptativa de pesos según disponibilidad de evidencia
        float pesoColab = colab.tieneSenal ? 0.50f : 0.0f;
        float pesoCont = cont.tieneSenal ? (colab.tieneSenal ? 0.28f : 0.45f) : 0.0f;
        float pesoDemo = 1.0f - pesoColab - pesoCont;

        float score = (colab.tieneSenal ? colab.puntuacion * pesoColab : 0f)
                + (cont.tieneSenal ? cont.puntuacion * pesoCont : 0f)
                + demo.puntuacion * pesoDemo;
        score = Math.max(0f, Math.min(5f, score));

        // Confianza basada en densidad de evidencias
        float confianza = 0.25f;
        if (colab.tieneSenal) {
            confianza += Math.min(0.40f, colab.pesoTotalSimilitud * 0.28f);
        }
        if (cont.tieneSenal) {
            confianza += 0.18f;
        }
        if (demo.numReviewsLocal > 0) {
            confianza += Math.min(0.17f, demo.numReviewsLocal * 0.04f);
        }
        confianza = Math.max(0.15f, Math.min(0.98f, confianza));

        // Determinar estrategia principal y construir explicación humana
        String estrategia;
        if (colab.tieneSenal && cont.tieneSenal) {
            estrategia = "Híbrida (Colaborativo + Contenido)";
        } else if (colab.tieneSenal) {
            estrategia = "Filtrado Colaborativo";
        } else if (cont.tieneSenal) {
            estrategia = "Basado en Contenido + Demográfico";
        } else {
            estrategia = "Arranque en Frío (Cohorte + Bayesiano)";
        }

        List<String> motivos = new ArrayList<>();
        if (colab.tieneSenal && colab.mejorVecinoNick != null) {
            motivos.add(String.format(Locale.US,
                    "Usuarios con gustos afines como '%s' (similitud %.0f%%) lo valoraron positivamente (est. %.2f★)",
                    colab.mejorVecinoNick, colab.mejorSimilitud * 100f, colab.puntuacion));
        }
        if (cont.tieneSenal && !cont.detalle.isEmpty()) {
            motivos.add(cont.detalle);
        }
        motivos.add(demo.detalle);

        String explicacion = String.join(". ", motivos) + ".";
        return new RecommendationItem(candidato, score, confianza, estrategia, explicacion);
    }

    private ResultadoColaborativo calcularSenalColaborativa(
            Cliente usuario,
            Local candidato,
            Map<Cliente, Map<Local, Float>> matrizRatings) {
        Map<Local, Float> ratingsU = matrizRatings.get(usuario);
        if (ratingsU == null || ratingsU.isEmpty()) {
            return new ResultadoColaborativo(false, 0f, 0f, null, 0f);
        }
        float mediaU = mediaMapa(ratingsU);
        float num = 0f;
        float den = 0f;
        String mejorVecino = null;
        float mejorSim = 0f;

        for (Map.Entry<Cliente, Map<Local, Float>> entry : matrizRatings.entrySet()) {
            Cliente vecino = entry.getKey();
            if (vecino.equals(usuario)) {
                continue;
            }
            Map<Local, Float> ratingsV = entry.getValue();
            if (!ratingsV.containsKey(candidato)) {
                continue;
            }
            float sim = calcularSimilitudUsuarios(ratingsU, mediaU, ratingsV);
            if (sim > 0.05f) {
                float mediaV = mediaMapa(ratingsV);
                num += sim * (ratingsV.get(candidato) - mediaV);
                den += Math.abs(sim);
                if (sim > mejorSim) {
                    mejorSim = sim;
                    mejorVecino = vecino.getNick();
                }
            }
        }

        if (den <= 0f) {
            return new ResultadoColaborativo(false, 0f, 0f, null, 0f);
        }
        float pred = Math.max(0f, Math.min(5f, mediaU + (num / den)));
        return new ResultadoColaborativo(true, pred, den, mejorVecino, mejorSim);
    }

    private float calcularSimilitudUsuarios(
            Map<Local, Float> ratingsU,
            float mediaU,
            Map<Local, Float> ratingsV) {
        List<Local> comunes = new ArrayList<>();
        for (Local l : ratingsU.keySet()) {
            if (ratingsV.containsKey(l)) {
                comunes.add(l);
            }
        }
        if (comunes.isEmpty()) {
            return 0f;
        }
        float mediaV = mediaMapa(ratingsV);
        double prod = 0.0;
        double normU = 0.0;
        double normV = 0.0;
        for (Local l : comunes) {
            double du = ratingsU.get(l) - mediaU;
            double dv = ratingsV.get(l) - mediaV;
            prod += du * dv;
            normU += du * du;
            normV += dv * dv;
        }
        if (normU > 1e-6 && normV > 1e-6) {
            return (float) (prod / (Math.sqrt(normU) * Math.sqrt(normV)));
        }
        // Si alguno tiene varianza cero (todas sus notas iguales), emplear similitud por cercanía absoluta
        double sumaCercania = 0.0;
        for (Local l : comunes) {
            double diff = Math.abs(ratingsU.get(l) - ratingsV.get(l));
            sumaCercania += Math.max(0.0, 1.0 - (diff / 5.0));
        }
        return (float) (sumaCercania / comunes.size()) * 0.85f;
    }

    private PerfilContenido construirPerfilContenido(
            BusinessSystem bs,
            Cliente cliente,
            Map<Local, Float> historialCliente) {
        PerfilContenido perfil = new PerfilContenido();
        List<Local> localesApreciados = new ArrayList<>();

        for (Map.Entry<Local, Float> e : historialCliente.entrySet()) {
            if (e.getValue() >= 3.5f) {
                localesApreciados.add(e.getKey());
            }
        }
        Reserva[] reservasCliente = bs.obtenerReservas(cliente);
        if (reservasCliente != null) {
            for (Reserva r : reservasCliente) {
                if (r.getLocal() instanceof Local) {
                    localesApreciados.add((Local) r.getLocal());
                }
            }
        }

        float sumaPrecios = 0f;
        int cuentaRest = 0;
        for (Local l : localesApreciados) {
            perfil.vacio = false;
            String tipo = obtenerTipoLocal(l);
            perfil.frecuenciaTipos.merge(tipo, 1, Integer::sum);
            if (l.getDireccion() != null && l.getDireccion().getLocalidad() != null) {
                perfil.ciudadesFavoritas.add(l.getDireccion().getLocalidad().toLowerCase(Locale.ROOT));
            }
            if (l instanceof Bar) {
                for (String esp : ((Bar) l).getEspecialidades()) {
                    perfil.especialidadesFavoritas.add(esp.toLowerCase(Locale.ROOT));
                }
            } else if (l instanceof Restaurante) {
                sumaPrecios += ((Restaurante) l).getPrecioEstimado();
                cuentaRest++;
            }
        }
        if (cuentaRest > 0) {
            perfil.precioMedioPreferido = sumaPrecios / cuentaRest;
        }
        return perfil;
    }

    private ResultadoContenido calcularSenalContenido(Local candidato, PerfilContenido perfil) {
        if (perfil.vacio) {
            return new ResultadoContenido(false, 0f, "");
        }
        float afinidad = 0.40f;
        List<String> coincidencias = new ArrayList<>();

        String tipo = obtenerTipoLocal(candidato);
        if (perfil.frecuenciaTipos.containsKey(tipo)) {
            afinidad += 0.22f;
            coincidencias.add("encaja con tu preferencia por " + tipo + "s");
        }

        if (candidato.getDireccion() != null && candidato.getDireccion().getLocalidad() != null) {
            String ciudad = candidato.getDireccion().getLocalidad();
            if (perfil.ciudadesFavoritas.contains(ciudad.toLowerCase(Locale.ROOT))) {
                afinidad += 0.16f;
                coincidencias.add("ubicado en tu zona habitual (" + ciudad + ")");
            }
        }

        if (candidato instanceof Bar && !perfil.especialidadesFavoritas.isEmpty()) {
            List<String> tagsMatch = new ArrayList<>();
            for (String esp : ((Bar) candidato).getEspecialidades()) {
                if (perfil.especialidadesFavoritas.contains(esp.toLowerCase(Locale.ROOT))) {
                    tagsMatch.add(esp);
                }
            }
            if (!tagsMatch.isEmpty()) {
                afinidad += Math.min(0.22f, tagsMatch.size() * 0.12f);
                coincidencias.add("comparte especialidades favoritas " + tagsMatch);
            }
        } else if (candidato instanceof Restaurante && perfil.precioMedioPreferido > 0f) {
            float precio = ((Restaurante) candidato).getPrecioEstimado();
            float diferenciaRelativa = Math.abs(precio - perfil.precioMedioPreferido)
                    / Math.max(20f, perfil.precioMedioPreferido);
            if (diferenciaRelativa <= 0.35f) {
                afinidad += 0.18f;
                coincidencias.add(String.format(Locale.US,
                        "precio estimado (%.0f €) acorde a tu rango habitual", precio));
            }
        }

        float notaContenido = Math.max(0f, Math.min(5f, afinidad * 5.0f));
        String texto = coincidencias.isEmpty()
                ? "Perfil compatible con tu historial de visitas"
                : "Afinidad de perfil: " + String.join(", ", coincidencias);
        return new ResultadoContenido(true, notaContenido, texto);
    }

    private ResultadoDemografico calcularSenalDemograficaYBayesiana(
            Cliente cliente,
            Local candidato,
            List<Review> reviewsValidas,
            float mediaGlobal) {
        int edadCliente = Period.between(cliente.getFechaNacimiento(), LocalDate.now()).getYears();
        int edadMin = Math.max(14, edadCliente - 7);
        int edadMax = edadCliente + 7;

        float sumaLocal = 0f;
        int cuentaLocal = 0;
        float sumaCohorte = 0f;
        int cuentaCohorte = 0;

        for (Review r : reviewsValidas) {
            if (!candidato.equals(r.getLocal())) {
                continue;
            }
            sumaLocal += r.getValoracion();
            cuentaLocal++;
            if (r.getCliente() != null && r.getCliente().getFechaNacimiento() != null) {
                LocalDate fechaRef = r.getFechaGeneracion() != null ? r.getFechaGeneracion() : LocalDate.now();
                int edadAutor = Period.between(r.getCliente().getFechaNacimiento(), fechaRef).getYears();
                if (edadAutor >= edadMin && edadAutor <= edadMax) {
                    sumaCohorte += r.getValoracion();
                    cuentaCohorte++;
                }
            }
        }

        float mediaLocal = cuentaLocal > 0 ? (sumaLocal / cuentaLocal) : mediaGlobal;
        float bayesiana = ((cuentaLocal * mediaLocal) + (PRIOR_BAYESIANO_M * mediaGlobal))
                / (cuentaLocal + PRIOR_BAYESIANO_M);

        float scoreFinal;
        String detalle;
        if (cuentaCohorte > 0) {
            float mediaCohorte = sumaCohorte / cuentaCohorte;
            scoreFinal = (0.55f * mediaCohorte) + (0.45f * bayesiana);
            detalle = String.format(Locale.US,
                    "Nota media en tu franja de edad (%d–%d años): %.2f★; reputación Bayesiana: %.2f★ (%d reviews)",
                    edadMin, edadMax, mediaCohorte, bayesiana, cuentaLocal);
        } else if (cuentaLocal > 0) {
            scoreFinal = bayesiana;
            detalle = String.format(Locale.US,
                    "Reputación ponderada Bayesiana: %.2f★ sobre %d valoraciones verificadas",
                    bayesiana, cuentaLocal);
        } else {
            scoreFinal = mediaGlobal;
            detalle = String.format(Locale.US,
                    "Local pendiente de estreno en valoraciones (estimación base %.2f★)",
                    mediaGlobal);
        }

        return new ResultadoDemografico(Math.max(0f, Math.min(5f, scoreFinal)), cuentaLocal, detalle);
    }

    private static List<Review> filtrarReviewsValidas(BusinessSystem bs, Set<Review> excluidas) {
        List<Review> validas = new ArrayList<>();
        for (Review r : bs.obtenerTodasLasReviews()) {
            if (!excluidas.contains(r)) {
                validas.add(r);
            }
        }
        return validas;
    }

    private static Map<Cliente, Map<Local, Float>> construirMatrizRatings(List<Review> reviews) {
        Map<Cliente, Map<Local, List<Integer>>> acum = new HashMap<>();
        for (Review r : reviews) {
            if (r.getCliente() == null || r.getLocal() == null) {
                continue;
            }
            acum.computeIfAbsent(r.getCliente(), k -> new HashMap<>())
                    .computeIfAbsent(r.getLocal(), k -> new ArrayList<>())
                    .add(r.getValoracion());
        }
        Map<Cliente, Map<Local, Float>> matriz = new HashMap<>();
        for (Map.Entry<Cliente, Map<Local, List<Integer>>> uEntry : acum.entrySet()) {
            Map<Local, Float> mapaLocales = new HashMap<>();
            for (Map.Entry<Local, List<Integer>> lEntry : uEntry.getValue().entrySet()) {
                float s = 0f;
                for (int v : lEntry.getValue()) {
                    s += v;
                }
                mapaLocales.put(lEntry.getKey(), s / lEntry.getValue().size());
            }
            matriz.put(uEntry.getKey(), mapaLocales);
        }
        return matriz;
    }

    private static float calcularMediaGlobal(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return MEDIA_POR_DEFECTO;
        }
        float suma = 0f;
        for (Review r : reviews) {
            suma += r.getValoracion();
        }
        return suma / reviews.size();
    }

    private static float mediaMapa(Map<Local, Float> mapa) {
        if (mapa.isEmpty()) {
            return MEDIA_POR_DEFECTO;
        }
        float s = 0f;
        for (float v : mapa.values()) {
            s += v;
        }
        return s / mapa.size();
    }

    private static String obtenerTipoLocal(Local l) {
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

    private static final class PerfilContenido {
        boolean vacio = true;
        final Map<String, Integer> frecuenciaTipos = new HashMap<>();
        final Set<String> ciudadesFavoritas = new HashSet<>();
        final Set<String> especialidadesFavoritas = new HashSet<>();
        float precioMedioPreferido = -1f;
    }

    private static final class ResultadoColaborativo {
        final boolean tieneSenal;
        final float puntuacion;
        final float pesoTotalSimilitud;
        final String mejorVecinoNick;
        final float mejorSimilitud;

        ResultadoColaborativo(boolean tieneSenal, float puntuacion, float pesoTotalSimilitud,
                String mejorVecinoNick, float mejorSimilitud) {
            this.tieneSenal = tieneSenal;
            this.puntuacion = puntuacion;
            this.pesoTotalSimilitud = pesoTotalSimilitud;
            this.mejorVecinoNick = mejorVecinoNick;
            this.mejorSimilitud = mejorSimilitud;
        }
    }

    private static final class ResultadoContenido {
        final boolean tieneSenal;
        final float puntuacion;
        final String detalle;

        ResultadoContenido(boolean tieneSenal, float puntuacion, String detalle) {
            this.tieneSenal = tieneSenal;
            this.puntuacion = puntuacion;
            this.detalle = detalle;
        }
    }

    private static final class ResultadoDemografico {
        final float puntuacion;
        final int numReviewsLocal;
        final String detalle;

        ResultadoDemografico(float puntuacion, int numReviewsLocal, String detalle) {
            this.puntuacion = puntuacion;
            this.numReviewsLocal = numReviewsLocal;
            this.detalle = detalle;
        }
    }
}
