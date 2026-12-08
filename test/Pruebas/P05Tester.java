package Pruebas;

import GSILabs.BModel.Bar;
import GSILabs.BModel.Cliente;
import GSILabs.BModel.Direccion;
import GSILabs.BModel.Local;
import GSILabs.BModel.Reserva;
import GSILabs.BModel.Restaurante;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;
import GSILabs.BSystem.IntelligenceSystemFacade;
import GSILabs.BSystem.PublicBusinessSystem;
import GSILabs.connect.AdminGateway;
import GSILabs.connect.BusinessServer;
import GSILabs.connect.ClientGateway;
import GSILabs.connect.IntelligenceGateway;
import GSILabs.controller.GSIController;
import GSILabs.intelligence.AuditAlertLevel;
import GSILabs.intelligence.AuditDecisionRecord;
import GSILabs.intelligence.AuditFinding;
import GSILabs.intelligence.BIDashboardSnapshot;
import GSILabs.intelligence.BusinessIntelligenceService;
import GSILabs.intelligence.DemoScenarioBuilder;
import GSILabs.intelligence.ExpertAuditEngine;
import GSILabs.intelligence.LocalKPISummary;
import GSILabs.intelligence.RecommendationEngine;
import GSILabs.intelligence.RecommendationItem;
import GSILabs.persistence.BIReportExporter;
import GSILabs.view.GSIIntelligenceApp;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.xml.parsers.DocumentBuilderFactory;
import org.jopendocument.dom.spreadsheet.SpreadSheet;
import org.w3c.dom.Document;

/**
 * Suite de pruebas automatizadas integral para la Práctica 05 (GSIGR02).
 *
 * <p>Valida de forma autónoma (sin dependencias externas de testing) los 6 bloques
 * fundamentales de la solución:
 * <ol>
 *   <li>Sistema Experto Antifraude ({@link ExpertAuditEngine}): reglas R01–R07, explicaciones y retroalimentación.</li>
 *   <li>Sistema de Recomendación Híbrido ({@link RecommendationEngine}): personalización, cold-start, filtro fraude y RMSE.</li>
 *   <li>Business Intelligence y Cubos OLAP ({@link BusinessIntelligenceService}): KPIs, media Bayesiana, cohortes e insights.</li>
 *   <li>Interoperabilidad y Exportación Multi-formato ({@link BIReportExporter}): ODS (4 hojas), JSON, CSV y XML DOM.</li>
 *   <li>Integración Distribuida Java RMI ({@link IntelligenceGateway} + {@link GSIController}): convivencia con P04, concurrencia y reconexión.</li>
 *   <li>Renderizado MVC / Swing Offscreen ({@link GSIIntelligenceApp}): validación de las 5 pestañas sin abrir ventana.</li>
 * </ol>
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public class P05Tester {

    private static final int BASE_TEST_PORT = 11130;
    private static int totalPruebas = 0;
    private static int pruebasCorrectas = 0;
    private static int pruebasFallidas = 0;

    /**
     * Constructor por defecto de P05Tester.
     */
    public P05Tester() {
    }

    private static void comprobar(boolean condicion, String descripcion) {
        totalPruebas++;
        if (condicion) {
            pruebasCorrectas++;
            System.out.println("  [OK] " + descripcion);
        } else {
            pruebasFallidas++;
            System.err.println("  [FALLO] " + descripcion);
        }
    }

    private static Registry crearRegistroPruebas(int[] puertoOut) throws RemoteException {
        RemoteException ultimoError = null;
        for (int p = BASE_TEST_PORT; p <= BASE_TEST_PORT + 20; p++) {
            try {
                Registry reg = LocateRegistry.createRegistry(p);
                puertoOut[0] = p;
                return reg;
            } catch (RemoteException e) {
                ultimoError = e;
            }
        }
        throw ultimoError != null ? ultimoError : new RemoteException("Sin puertos libres para registro RMI P05.");
    }

    /**
     * Ejecuta la batería completa de pruebas automatizadas de la Práctica 05.
     *
     * @param args Argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("=== INICIO DE PRUEBAS DE LA PRÁCTICA 05 (GSIGR02) ===");

        File tempDir = new File("tmp_p05_tester_exports");
        Registry registro = null;
        PublicBusinessSystem pbs = null;
        IntelligenceSystemFacade facade = null;

        try {
            // ------------------------------------------------------------------
            // 1. Pruebas del Sistema Experto Antifraude (Reglas R01-R07 + Retroalimentación)
            // ------------------------------------------------------------------
            System.out.println("\n[1/6] Pruebas del Sistema Experto Antifraude...");
            BusinessSystem bsDemo = DemoScenarioBuilder.crearSistemaEnriquecido();
            ExpertAuditEngine se = new ExpertAuditEngine();

            comprobar(se.getBaseConocimiento().size() == 7,
                    "La Base de Conocimiento carga exactamente las 7 reglas heurísticas de dominio");

            List<AuditFinding> hallazgos = se.auditarSistema(bsDemo);
            comprobar(!hallazgos.isEmpty(), "auditarSistema genera hallazgos evaluados sobre el escenario demo");

            AuditFinding hallazgoFake = null;
            AuditFinding hallazgoBomber = null;
            AuditFinding hallazgoTemporal = null;
            AuditFinding hallazgoReservaConflicto = null;
            for (AuditFinding f : hallazgos) {
                if ("fakeUser_1".equals(f.getNickCliente())) {
                    hallazgoFake = f;
                } else if ("troll_fast".equals(f.getNickCliente()) && hallazgoBomber == null) {
                    hallazgoBomber = f;
                } else if ("pablo_21".equals(f.getNickCliente()) && "Bar Casanova".equals(f.getNombreLocal())) {
                    hallazgoTemporal = f;
                } else if (AuditFinding.TIPO_RESERVA.equals(f.getTipoObjetivo()) && "marta".equals(f.getNickCliente())) {
                    hallazgoReservaConflicto = f;
                }
            }

            comprobar(hallazgoFake != null
                    && hallazgoFake.getNivel() == AuditAlertLevel.CRITICO
                    && hallazgoFake.getPuntuacionSospecha() >= 75
                    && !hallazgoFake.getReglasDisparadas().isEmpty(),
                    "R01+R03 detectan a fakeUser_1 como alerta CRÍTICA con traza explicativa");
            comprobar(hallazgoBomber != null
                    && hallazgoBomber.getPuntuacionSospecha() >= 50
                    && hallazgoBomber.getResumenExplicativo().contains("R02_RAFAGA_ACTIVIDAD"),
                    "R02 detecta la ráfaga de review-bombing en el mismo día");
            comprobar(hallazgoTemporal != null
                    && hallazgoTemporal.getResumenExplicativo().contains("R04_ANOMALIA_TEMPORAL"),
                    "R04 detecta el desfase temporal excesivo (> 90 días) entre visita y publicación");
            comprobar(hallazgoReservaConflicto != null
                    && hallazgoReservaConflicto.getPuntuacionSospecha() >= 50
                    && hallazgoReservaConflicto.getResumenExplicativo().contains("R06_RESERVAS_CONFLICTIVAS"),
                    "R06 detecta conflicto geográfico/horario entre reservas simultáneas de marta");

            // Prueba directa de R07 (descuento atípico >= 50% en cliente sin historial)
            Cliente diego = (Cliente) bsDemo.obtenerUsuario("diego");
            Restaurante restEuropa = (Restaurante) bsDemo.obtenerLocal(
                    new Direccion("Pamplona", "Navarra", "Calle Espoz y Mina", 11));
            Reserva resDescuentoAlto = new Reserva(
                    LocalDate.now().plusDays(15), LocalTime.of(21, 0), 65.0f, diego, restEuropa);
            AuditFinding hallazgoDto = se.evaluarReserva(resDescuentoAlto, bsDemo);
            comprobar(hallazgoDto != null && hallazgoDto.getResumenExplicativo().contains("R07_DESCUENTO_ANOMALO"),
                    "R07 detecta descuento atípico (>= 50%) en cliente sin historial previo");

            // Retroalimentación humana: marcar falso positivo reduce score a 0 y registra auditoría
            boolean marcadoFp = se.registrarDecisionReview(
                    bsDemo, hallazgoTemporal.getReview(), false, "auditor_test", "Visita verificada con ticket");
            AuditFinding reevaluadoFp = se.evaluarReview(hallazgoTemporal.getReview(), bsDemo);
            comprobar(marcadoFp && reevaluadoFp != null
                    && reevaluadoFp.isVerificadaLegitima() && reevaluadoFp.getPuntuacionSospecha() == 0,
                    "Retroalimentación de falso positivo marca la review como legítima y anula su score");

            // Retroalimentación humana: confirmar fraude elimina review del BusinessSystem y registra historial
            int revsAntes = bsDemo.obtenerTodasLasReviews().length;
            boolean confirmadoFraude = se.registrarDecisionReview(
                    bsDemo, hallazgoFake.getReview(), true, "auditor_test", "Cuenta bot confirmada");
            List<AuditDecisionRecord> logAuditoria = se.getHistorialAuditoria();
            comprobar(confirmadoFraude
                    && bsDemo.obtenerTodasLasReviews().length == revsAntes - 1
                    && logAuditoria.size() == 2
                    && "CONFIRMAR_FRAUDE".equals(logAuditoria.get(0).getAccion()),
                    "Confirmar fraude elimina la review del sistema y deja traza inmutable en el historial");

            // Supervisión humana de alertas sobre RESERVAS (falso positivo y confirmación/cancelación)
            boolean marcadoResFp = se.registrarDecisionReserva(
                    bsDemo, hallazgoReservaConflicto.getReserva(), false, "auditor_test", "Viaje confirmado entre ciudades");
            AuditFinding reevalResFp = se.evaluarReserva(hallazgoReservaConflicto.getReserva(), bsDemo);
            comprobar(marcadoResFp && reevalResFp != null
                    && reevalResFp.isVerificadaLegitima() && reevalResFp.getPuntuacionSospecha() == 0,
                    "Retroalimentación de falso positivo sobre reserva marca la alerta como legítima y anula su score");

            int reservasAntes = bsDemo.obtenerTodasLasReservas().length;
            boolean confirmadaResAnomala = se.registrarDecisionReserva(
                    bsDemo, hallazgoReservaConflicto.getReserva(), true, "auditor_test", "Reserva duplicada incompatible");
            List<AuditDecisionRecord> logTrasReserva = se.getHistorialAuditoria();
            comprobar(confirmadaResAnomala
                    && bsDemo.obtenerTodasLasReservas().length == reservasAntes - 1
                    && logTrasReserva.size() == 4
                    && "CONFIRMAR_ANOMALIA_RESERVA".equals(logTrasReserva.get(0).getAccion()),
                    "Confirmar anomalía en reserva cancela la reserva y registra CONFIRMAR_ANOMALIA_RESERVA");

            // ------------------------------------------------------------------
            // 2. Pruebas del Sistema de Recomendación Híbrido y RMSE Leave-One-Out
            // ------------------------------------------------------------------
            System.out.println("\n[2/6] Pruebas del Sistema de Recomendación Híbrido...");
            BusinessSystem bsRec = DemoScenarioBuilder.crearSistemaEnriquecido();
            ExpertAuditEngine seRec = new ExpertAuditEngine();
            RecommendationEngine recEngine = new RecommendationEngine();
            Set<Review> sospechosas = seRec.obtenerReviewsSospechosas(bsRec, AuditAlertLevel.ALTO.getUmbralMinimo());

            Cliente ana = (Cliente) bsRec.obtenerUsuario("ana");
            List<RecommendationItem> recsAna = recEngine.recomendar(bsRec, ana, null, 5, sospechosas);
            boolean ningunaVisitada = true;
            for (RecommendationItem item : recsAna) {
                for (Review r : bsRec.verReviews(item.getLocal())) {
                    if (ana.equals(r.getCliente())) {
                        ningunaVisitada = false;
                    }
                }
            }
            comprobar(recsAna.size() == 5 && ningunaVisitada,
                    "Recomendador devuelve 5 locales no valorados previamente por 'ana'");
            comprobar(recsAna.get(0).getPuntuacionPredicha() >= recsAna.get(recsAna.size() - 1).getPuntuacionPredicha()
                    && !recsAna.get(0).getExplicacion().isEmpty(),
                    "Recomendaciones ordenadas descendentemente con explicación personalizada no vacía");

            // Cold-start para cliente sin reviews (diego)
            Cliente diegoRec = (Cliente) bsRec.obtenerUsuario("diego");
            List<RecommendationItem> recsDiego = recEngine.recomendar(bsRec, diegoRec, "Pamplona", 4, sospechosas);
            boolean todasEnPamplona = !recsDiego.isEmpty();
            for (RecommendationItem item : recsDiego) {
                if (!"Pamplona".equalsIgnoreCase(item.getLocal().getDireccion().getLocalidad())) {
                    todasEnPamplona = false;
                }
            }
            comprobar(todasEnPamplona && recsDiego.size() <= 4,
                    "Cold-start para 'diego' (0 reviews) resuelve recomendaciones filtradas por Pamplona");

            // Evaluación offline RMSE Leave-One-Out
            float rmse = recEngine.evaluarRMSELeaveOneOut(bsRec, sospechosas);
            comprobar(rmse > 0f && rmse <= 2.5f,
                    "Evaluación Leave-One-Out devuelve un RMSE coherente (" + rmse + " en escala 0-5)");

            // ------------------------------------------------------------------
            // 3. Pruebas de Business Intelligence y Cubos OLAP
            // ------------------------------------------------------------------
            System.out.println("\n[3/6] Pruebas de Business Intelligence y OLAP...");
            BusinessIntelligenceService biService = new BusinessIntelligenceService();
            BIDashboardSnapshot snap = biService.generarSnapshot(bsRec, seRec, recEngine);

            comprobar(snap.getTotalLocales() == 12 && snap.getTotalClientes() == 11 && snap.getTotalDuenos() == 4,
                    "KPIs globales coinciden con el inventario exacto del escenario enriquecido");
            comprobar(snap.getCuboCiudades().size() == 4,
                    "Cubo OLAP geográfico agrupa las 4 ciudades navarras (Pamplona, Tudela, Estella, Tafalla)");
            comprobar(snap.getCuboCohortes().size() == 4,
                    "Cubo OLAP demográfico cubre las 4 cohortes de edad (14-24, 25-39, 40-59, 60+)");
            comprobar(snap.getAlertasActivas() > 0 && snap.getIndiceVeracidadDatos() < 100f
                    && snap.getValoracionMediaLimpia() > snap.getValoracionMediaBruta(),
                    "BI cuantifica el impacto del fraude (media limpia > media bruta y veracidad < 100%)");
            LocalKPISummary kpiGaucho = null;
            for (LocalKPISummary k : snap.getRankingLocales()) {
                if ("Bar Gaucho".equals(k.getLocal().getNombre())) {
                    kpiGaucho = k;
                    break;
                }
            }
            comprobar(kpiGaucho != null
                    && kpiGaucho.getNumReviews() == 4
                    && kpiGaucho.getNumReviewsLimpias() == 3
                    && kpiGaucho.getMediaLimpia() > kpiGaucho.getMediaBruta(),
                    "LocalKPISummary diferencia reviews totales (4) y limpias (3) en Bar Gaucho tras descontar fraude");
            comprobar(!snap.getInsightsDirectivos().isEmpty() && snap.toXML().contains("<cuadroMandoBI>"),
                    "BI genera consejos directivos proactivos y serialización XML válida");

            // ------------------------------------------------------------------
            // 4. Pruebas de Exportación Multi-Formato (ODS, JSON, CSV, XML)
            // ------------------------------------------------------------------
            System.out.println("\n[4/6] Pruebas de Exportación Multi-formato...");
            List<AuditFinding> findingsRec = seRec.auditarSistema(bsRec);
            File fOds = new File(tempDir, "test_bi.ods");
            File fJson = new File(tempDir, "test_bi.json");
            File fCsv = new File(tempDir, "test_bi.csv");
            File fXml = new File(tempDir, "test_bi.xml");

            boolean okOds = BIReportExporter.exportToODS(snap, findingsRec, fOds);
            SpreadSheet reabierto = okOds ? SpreadSheet.createFromFile(fOds) : null;
            comprobar(okOds && reabierto != null && reabierto.getSheetCount() == 4
                    && "Resumen_KPIs".equals(reabierto.getSheet(0).getName())
                    && "Ranking_Locales".equals(reabierto.getSheet(1).getName())
                    && "OLAP_Ciudades_Edades".equals(reabierto.getSheet(2).getName())
                    && "Auditoria_Fraude".equals(reabierto.getSheet(3).getName()),
                    "Exportación ODS genera libro válido reabrible con jOpenDocument y 4 hojas nombradas");

            boolean okJson = BIReportExporter.exportToJSON(snap, findingsRec, fJson);
            String jsonTxt = okJson ? new String(Files.readAllBytes(fJson.toPath()), StandardCharsets.UTF_8) : "";
            comprobar(okJson && jsonTxt.startsWith("{") && jsonTxt.trim().endsWith("}")
                    && jsonTxt.contains("\"kpisGlobales\"")
                    && jsonTxt.contains("\"cuboCohortes\"")
                    && jsonTxt.contains("\"hallazgosAuditoria\""),
                    "Exportación JSON produce documento UTF-8 estructurado con KPIs, cohortes y auditoría");

            boolean okCsv = BIReportExporter.exportToCSV(snap, fCsv);
            List<String> csvLines = okCsv ? Files.readAllLines(fCsv.toPath(), StandardCharsets.UTF_8) : new ArrayList<>();
            comprobar(okCsv && csvLines.size() == snap.getRankingLocales().size() + 1
                    && csvLines.get(0).startsWith("Posicion,Local,Tipo,Ciudad"),
                    "Exportación CSV genera cabecera y exactamente 1 fila por local analizado");

            boolean okXml = BIReportExporter.exportToXML(snap, findingsRec, logAuditoria, fXml);
            Document xmlDoc = okXml
                    ? DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(fXml)
                    : null;
            comprobar(okXml && xmlDoc != null
                    && "gsiIntelligenceReport".equals(xmlDoc.getDocumentElement().getTagName()),
                    "Exportación XML produce documento bien formado parseable por DOM");

            // ------------------------------------------------------------------
            // 5. Pruebas de Integración Distribuida RMI + Convivencia P04 + Reconexión
            // ------------------------------------------------------------------
            System.out.println("\n[5/6] Pruebas de Integración RMI (IntelligenceGateway + GSIController)...");
            BusinessSystem bsRmi = BusinessServer.crearSistemaPoblado();
            pbs = new PublicBusinessSystem(bsRmi);
            facade = new IntelligenceSystemFacade(pbs);

            Remote stubPbs = UnicastRemoteObject.exportObject(pbs, 0);
            Remote stubIntel = UnicastRemoteObject.exportObject(facade, 0);

            int[] puerto = new int[1];
            registro = crearRegistroPruebas(puerto);
            registro.rebind(BusinessServer.CLIENT_GATEWAY_TAG, stubPbs);
            registro.rebind(BusinessServer.ADMIN_GATEWAY_TAG, stubPbs);
            registro.rebind(BusinessServer.INTELLIGENCE_GATEWAY_TAG, stubIntel);

            Registry regCliente = LocateRegistry.getRegistry("localhost", puerto[0]);
            ClientGateway clientGw = (ClientGateway) regCliente.lookup(BusinessServer.CLIENT_GATEWAY_TAG);
            AdminGateway adminGw = (AdminGateway) regCliente.lookup(BusinessServer.ADMIN_GATEWAY_TAG);

            GSIController ctrl = new GSIController();
            ctrl.conectarRMI("localhost", puerto[0], BusinessServer.INTELLIGENCE_GATEWAY_TAG);
            comprobar(ctrl.isModoRemoto() && ctrl.obtenerTodosLosLocales().length == 8,
                    "GSIController se conecta por RMI a IntelligenceGateway y recupera los 8 locales base P04");

            // Flujo cruzado P04 -> P05 en vivo: AdminGateway inyecta review falsa -> IntelligenceGateway la detecta y elimina
            Bar barGaucho = (Bar) clientGw.getLocal("Bar Gaucho");
            boolean inyectada = Boolean.TRUE.equals(adminGw.insertaReviewFalsa(barGaucho, 0));
            List<AuditFinding> findingsRmi = ctrl.auditarSistema();
            AuditFinding detectadaRmi = null;
            for (AuditFinding f : findingsRmi) {
                if (f.getNickCliente().startsWith("fakeUser_") && "Bar Gaucho".equals(f.getNombreLocal())) {
                    detectadaRmi = f;
                    break;
                }
            }
            comprobar(inyectada && detectadaRmi != null && detectadaRmi.getNivel() == AuditAlertLevel.CRITICO,
                    "Integración viva P04→P05: review falsa de AdminGateway es detectada al instante vía IntelligenceGateway");

            boolean eliminadaPorSe = ctrl.resolverAlertaReview(
                    detectadaRmi.getReview(), true, "admin_rmi", "Limpieza remota verificada");
            comprobar(eliminadaPorSe && !ctrl.obtenerHistorialAuditoria().isEmpty(),
                    "Resolución remota de fraude elimina la review y persiste el registro de auditoría en el servidor");

            // Flujo de alerta y resolución remota sobre RESERVAS conflictivas (R06 vía RMI)
            Local restRodero = clientGw.getLocal("Restaurante Rodero");
            Local barLaCepa = clientGw.getLocal("Bar La Cepa");
            LocalDate fechaConflicto = LocalDate.now().plusDays(10);
            boolean r1Ok = ctrl.registrarReservaCliente("ana", restRodero, fechaConflicto, LocalTime.of(21, 0));
            boolean r2Ok = ctrl.registrarReservaCliente("ana", barLaCepa, fechaConflicto, LocalTime.of(21, 30));
            List<AuditFinding> findingsReservaRmi = ctrl.auditarSistema();
            AuditFinding conflictoAna = null;
            for (AuditFinding f : findingsReservaRmi) {
                if (AuditFinding.TIPO_RESERVA.equals(f.getTipoObjetivo()) && "ana".equals(f.getNickCliente())) {
                    conflictoAna = f;
                    break;
                }
            }
            boolean resueltaReservaRmi = conflictoAna != null && ctrl.resolverAlertaReserva(
                    conflictoAna.getReserva(), true, "admin_rmi", "Conflicto horario entre ciudades verificado");
            Reserva[] reservasAnaTras = ctrl.obtenerReservasDeCliente("ana");
            comprobar(r1Ok && r2Ok && conflictoAna != null && resueltaReservaRmi && reservasAnaTras.length == 1,
                    "Resolución remota RMI de alerta de reserva R06 cancela la reserva conflictiva y conserva la restante");

            // Concurrencia RMI cruzada (8 hilos mezclando ClientGateway, AdminGateway e IntelligenceGateway)
            int hilos = 8;
            ExecutorService pool = Executors.newFixedThreadPool(hilos);
            CountDownLatch listos = new CountDownLatch(hilos);
            CountDownLatch inicio = new CountDownLatch(1);
            CountDownLatch fin = new CountDownLatch(hilos);
            AtomicInteger errores = new AtomicInteger(0);
            for (int t = 0; t < hilos; t++) {
                final int idx = t;
                pool.submit(() -> {
                    try {
                        listos.countDown();
                        inicio.await();
                        for (int k = 0; k < 4; k++) {
                            if (idx % 2 == 0) {
                                ctrl.obtenerSnapshotBI();
                                ctrl.recomendarLocales("ana", null, 3, true);
                            } else {
                                clientGw.mejorBar("Pamplona");
                                ctrl.auditarSistema();
                            }
                        }
                    } catch (Throwable ex) {
                        errores.incrementAndGet();
                    } finally {
                        fin.countDown();
                    }
                });
            }
            listos.await(5, TimeUnit.SECONDS);
            inicio.countDown();
            boolean okPool = fin.await(20, TimeUnit.SECONDS);
            pool.shutdownNow();
            comprobar(okPool && errores.get() == 0,
                    "8 hilos concurrentes combinando ClientGateway e IntelligenceGateway finalizan sin condiciones de carrera");

            // Caída y reconexión automática transparente en GSIController
            UnicastRemoteObject.unexportObject(facade, true);
            facade = new IntelligenceSystemFacade(pbs);
            Remote nuevoStubIntel = UnicastRemoteObject.exportObject(facade, 0);
            registro.rebind(BusinessServer.INTELLIGENCE_GATEWAY_TAG, nuevoStubIntel);
            BIDashboardSnapshot snapTrasReconexion = ctrl.obtenerSnapshotBI();
            comprobar(snapTrasReconexion != null && snapTrasReconexion.getTotalLocales() == 8,
                    "GSIController renueva el stub automáticamente tras reinicio/reexportación del servidor RMI");

            ctrl.volverAModoLocal();
            comprobar(!ctrl.isModoRemoto(), "GSIController conmuta limpiamente de vuelta a Modo Local");

            // ------------------------------------------------------------------
            // 6. Pruebas de Renderizado MVC / Swing Offscreen (sin abrir ventana)
            // ------------------------------------------------------------------
            System.out.println("\n[6/6] Pruebas de Renderizado Offscreen Swing + Java2D...");
            GSIController ctrlUi = new GSIController();
            GSIIntelligenceApp app = new GSIIntelligenceApp(ctrlUi);
            boolean todasRenderizadas = app.getTabs().getTabCount() == 5;
            for (int tab = 0; tab < app.getTabs().getTabCount(); tab++) {
                BufferedImage img = app.renderOffscreen(tab, 1280, 780);
                if (img == null || img.getWidth() != 1280 || img.getHeight() != 780) {
                    todasRenderizadas = false;
                }
            }
            comprobar(todasRenderizadas,
                    "Las 5 pestañas de GSIIntelligenceApp y sus gráficos Java2D renderizan offscreen sin excepciones");

        } catch (Exception e) {
            pruebasFallidas++;
            System.err.println("  [ERROR INESPERADO] " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace(System.err);
        } finally {
            borrarRecursivo(tempDir);
            if (facade != null) {
                try {
                    UnicastRemoteObject.unexportObject(facade, true);
                } catch (Exception ignored) {
                }
            }
            if (pbs != null) {
                try {
                    UnicastRemoteObject.unexportObject(pbs, true);
                } catch (Exception ignored) {
                }
            }
            if (registro != null) {
                try {
                    UnicastRemoteObject.unexportObject(registro, true);
                } catch (Exception ignored) {
                }
            }
        }

        System.out.println("\n=== RESUMEN P05Tester: " + pruebasCorrectas + "/" + totalPruebas
                + " pruebas correctas, " + pruebasFallidas + " fallidas ===");
        if (pruebasFallidas > 0) {
            System.exit(1);
        }
    }

    private static void borrarRecursivo(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        if (f.isDirectory()) {
            File[] hijos = f.listFiles();
            if (hijos != null) {
                for (File hijo : hijos) {
                    borrarRecursivo(hijo);
                }
            }
        }
        f.delete();
    }
}
