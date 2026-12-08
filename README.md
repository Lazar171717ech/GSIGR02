# GSIGR02 — Gestión de Sistemas de Información (UPNA)

Proyecto de prácticas de la asignatura **Gestión de Sistemas de Información** (Curso 2026/2027) desarrollado por el **Grupo 02**:
* Joel Vílchez
* Urko Inés
* Aimar Ijurko
* Iker Fernández
* Pablo Lázaro
* Pablo Mosquera
* Juan Garbayo

## Estructura del Proyecto

* `src/GSILabs/BModel`: Modelo de dominio, implementación de `XMLRepresentable` (Práctica 01 y Práctica 03 - Ejercicio 1) y de `Serializable` para su envío por RMI (Práctica 04 - Ejercicio 2).
* `src/GSILabs/BSystem`: Lógica de negocio (`BusinessSystem`), importación ODS y persistencia/carga XML (Prácticas 01, 02 y 03), fachada remota `PublicBusinessSystem` (Práctica 04) y fachada concurrente `IntelligenceSystemFacade` (Práctica 05).
* `src/GSILabs/persistence`: `XMLParser`, `XMLParsingException` (Práctica 03) y exportador ejecutivo multi-formato `BIReportExporter` para ODS, JSON, CSV y XML (Práctica 05).
* `src/GSILabs/serializable`: Interfaz oficial `XMLRepresentable`.
* `src/GSILabs/connect`: Interfaces remotas (`LocalFinder`, `ClientGateway`, `AdminGateway` de P04 e `IntelligenceGateway` de P05), servidor `BusinessServer` y clientes de consola `ClientHub` y `AdminHub`.
* `src/GSILabs/intelligence`: Núcleo de procesamiento avanzado de la Práctica 05: Sistema Experto antifraude basado en 7 reglas con trazabilidad sobre reseñas y reservas (`ExpertAuditEngine`), Sistema de Recomendación Híbrido con evaluación RMSE (`RecommendationEngine`), motor de Business Intelligence y cubos OLAP (`BusinessIntelligenceService`) y escenario enriquecido (`DemoScenarioBuilder`).
* `src/GSILabs/controller`: Controlador dual MVC (`GSIController`) capaz de conmutar entre modo local autónomo y modo distribuido Java RMI con reconexión automática.
* `src/GSILabs/view`: Interfaz gráfica de escritorio en Java Swing + gráficos vectoriales Java2D (`GSIIntelligenceApp`, `DashboardBIPanel`, `RecommenderClientPanel`, `OwnerMISPanel`, `ExpertAuditPanel`, `SystemExplorerPanel`, `AnalyticsChartsPanel`, `UITheme`).
* `test/Pruebas`: Suites automatizadas de pruebas (`P03Tester`, `P03Ej01Tester`, `P03HardcoreTester`, `P04Tester`, `P05Tester`).
* `P03Ej01Gr02.md`: Informe justificativo del diseño de relaciones en XML (Práctica 03 - Ejercicio 1, < 400 palabras).
* `Gr02P04Ej01.pdf` y `Gr02P04Ej02.pdf`: Documentación oficial de la Práctica 04 (Java RMI).
* `Gr02P05Propuesta.pdf`: Propuesta formal de la Práctica 05 (objetivos, vinculación teoría-práctica, sistema de valoración y extensiones).
* `Gr02P05Memoria.pdf`: Memoria técnica, arquitectura y guía de usuario/defensa de la Práctica 05.

## Práctica 04: Servidor y Clientes RMI de Consola

1. Ejecutar `GSILabs.connect.BusinessServer` (puerto `1099` por defecto; publica `ClientGateway`, `AdminGateway` e `IntelligenceGateway`).
2. Ejecutar `GSILabs.connect.ClientHub` (tag `ClientGateway`) y `GSILabs.connect.AdminHub` (tag `AdminGateway`). Piden dirección, puerto y tag por consola (o aceptan argumentos `[host] [puerto] [tag]`).
3. Para probar entre máquinas, lanzar el servidor en una y los clientes en otra indicando la IP del servidor.

## Práctica 05: Cómo Compilar y Ejecutar

El proyecto es 100 % autocontenido (Java 17 UTF-8 y única librería incluida `lib/jOpenDocument-1.5.jar`). En NetBeans basta con abrir `GSIGR02` y pulsar **Run Project (F6)** para abrir directamente la interfaz gráfica `GSILabs.view.GSIIntelligenceApp`.

### Compilación manual (CLI)
```bash
mkdir -p build/classes build/test/classes
javac --release 17 -encoding UTF-8 -cp "lib/jOpenDocument-1.5.jar" -d build/classes $(find src -name "*.java")
javac --release 17 -encoding UTF-8 -cp "lib/jOpenDocument-1.5.jar:build/classes" -d build/test/classes $(find test -name "*.java")
```

### Ejecución de la Interfaz Gráfica (Modo Local o Conectada a RMI)
```bash
# 1. Lanzar la aplicación gráfica (arranca en Modo Local con el escenario enriquecido)
java -cp "lib/jOpenDocument-1.5.jar:build/classes" GSILabs.view.GSIIntelligenceApp

# 2. (Opcional) Arrancar el servidor RMI en otra terminal para conectar desde la pestaña 5
java -cp "lib/jOpenDocument-1.5.jar:build/classes" GSILabs.connect.BusinessServer
```

### Ejecución de las Suites de Pruebas Automatizadas (P01–P05)
```bash
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" GSILabs.BTesting.P01.Tester
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" Pruebas.P03Ej01Tester
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" Pruebas.P03Tester
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" Pruebas.P03HardcoreTester
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" Pruebas.P04Tester
java -cp "lib/jOpenDocument-1.5.jar:build/classes:build/test/classes" Pruebas.P05Tester
```
