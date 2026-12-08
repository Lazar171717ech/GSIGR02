package GSILabs.intelligence;

import GSILabs.BModel.Bar;
import GSILabs.BModel.Cliente;
import GSILabs.BModel.Contestacion;
import GSILabs.BModel.Direccion;
import GSILabs.BModel.Dueño;
import GSILabs.BModel.Pub;
import GSILabs.BModel.Restaurante;
import GSILabs.BModel.Review;
import GSILabs.BSystem.BusinessSystem;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Factoría de escenario enriquecido multi-ciudad para demostración de los módulos
 * avanzados de la Práctica 05 (Business Intelligence, OLAP, Recomendador Híbrido
 * y Sistema Experto Antifraude).
 *
 * <p>Se mantiene completamente separada de {@code BusinessServer.crearSistemaPoblado()}
 * para preservar intactas todas las aserciones de la suite de regresión {@code P04Tester}.
 *
 * @author Joel Vílchez, Urko Inés, Aimar Ijurko, Iker Fernández, Pablo Lázaro, Pablo Mosquera, Juan Garbayo
 */
public final class DemoScenarioBuilder {

    private DemoScenarioBuilder() {
    }

    /**
     * Crea un {@link BusinessSystem} poblado con un escenario completo de Navarra
     * (Pamplona, Tudela, Estella y Tafalla): 12 locales, 11 clientes de las cuatro
     * cohortes demográficas, 4 dueños, reservas (incluyendo un conflicto horario/geográfico
     * detectable por {@link ExpertAuditEngine}), y reviews variadas incluyendo un patrón
     * sintético {@code fakeUser_1} y una ráfaga de review-bombing para demostrar el
     * Sistema Experto y el impacto sobre los KPIs de Business Intelligence.
     *
     * @return Instancia enriquecida de {@link BusinessSystem}.
     */
    public static BusinessSystem crearSistemaEnriquecido() {
        BusinessSystem bs = new BusinessSystem();

        // Clientes cubriendo las 4 cohortes de edad: 14-24, 25-39, 40-59, 60+
        Cliente lucia = new Cliente("lucia_22", "luciaPass", LocalDate.of(2004, 5, 12));
        Cliente pablo = new Cliente("pablo_21", "pabloPass", LocalDate.of(2005, 9, 3));
        Cliente ana = new Cliente("ana", "ana1234", LocalDate.of(1995, 3, 15));
        Cliente carlos = new Cliente("carlos", "carlos1234", LocalDate.of(1990, 7, 22));
        Cliente marta = new Cliente("marta", "marta1234", LocalDate.of(1998, 11, 5));
        Cliente diego = new Cliente("diego", "diego1234", LocalDate.of(1988, 1, 30)); // Cold-start (0 reviews)
        Cliente javier = new Cliente("javier_48", "javierPass", LocalDate.of(1978, 4, 19));
        Cliente elena = new Cliente("elena_52", "elenaPass", LocalDate.of(1974, 8, 28));
        Cliente antonio = new Cliente("antonio_66", "antonioPass", LocalDate.of(1960, 2, 11));
        Cliente fakeBot = new Cliente("fakeUser_1", "fakePass123", LocalDate.of(1999, 6, 1));
        Cliente bomber = new Cliente("troll_fast", "trollPass", LocalDate.of(1997, 10, 14));

        bs.nuevoUsuario(lucia);
        bs.nuevoUsuario(pablo);
        bs.nuevoUsuario(ana);
        bs.nuevoUsuario(carlos);
        bs.nuevoUsuario(marta);
        bs.nuevoUsuario(diego);
        bs.nuevoUsuario(javier);
        bs.nuevoUsuario(elena);
        bs.nuevoUsuario(antonio);
        bs.nuevoUsuario(fakeBot);
        bs.nuevoUsuario(bomber);

        // Dueños
        Dueño dTxoko = new Dueño("dueno_txoko", "pass1", LocalDate.of(1978, 4, 10));
        Dueño dEuropa = new Dueño("dueno_europa", "pass2", LocalDate.of(1975, 9, 12));
        Dueño dSubsuelo = new Dueño("dueno_subsuelo", "pass3", LocalDate.of(1982, 6, 18));
        Dueño dRibera = new Dueño("dueno_ribera", "pass4", LocalDate.of(1972, 12, 2));

        bs.nuevoUsuario(dTxoko);
        bs.nuevoUsuario(dEuropa);
        bs.nuevoUsuario(dSubsuelo);
        bs.nuevoUsuario(dRibera);

        // Locales en Pamplona
        Bar barTxoko = new Bar("Bar Txoko",
                new Direccion("Pamplona", "Navarra", "Plaza del Castillo", 20),
                "Pintxos tradicionales y amplia terraza en el centro histórico");
        barTxoko.agregarEspecialidad("Tortilla");
        barTxoko.agregarEspecialidad("Croquetas");
        barTxoko.agregarEspecialidad("Vinos de Navarra");

        Bar barGaucho = new Bar("Bar Gaucho",
                new Direccion("Pamplona", "Navarra", "Calle Espoz y Mina", 7),
                "Referente gastronómico en pintxos de foie y trufa");
        barGaucho.agregarEspecialidad("Foie");
        barGaucho.agregarEspecialidad("Erizo");
        barGaucho.agregarEspecialidad("Tortilla");

        Bar barFitero = new Bar("Bar Fitero",
                new Direccion("Pamplona", "Navarra", "Calle Estafeta", 58),
                "Bar clásico de la calle Estafeta con fritos caseros");
        barFitero.agregarEspecialidad("Frito de pimiento");
        barFitero.agregarEspecialidad("Croquetas");

        Restaurante restEuropa = new Restaurante("Restaurante Europa",
                new Direccion("Pamplona", "Navarra", "Calle Espoz y Mina", 11),
                "Cocina navarra de autor con producto de temporada",
                75.0f, 60, 8);

        Restaurante restRodero = new Restaurante("Restaurante Rodero",
                new Direccion("Pamplona", "Navarra", "Calle Emilio Arrieta", 3),
                "Alta cocina contemporánea y menú degustación",
                85.0f, 50, 6);

        Restaurante restBaserri = new Restaurante("Restaurante Baserri",
                new Direccion("Pamplona", "Navarra", "Calle San Nicolás", 32),
                "Asador tradicional, brasa y pintxos premiados",
                42.0f, 80, 10);

        Pub pubSubsuelo = new Pub("Pub Subsuelo",
                new Direccion("Pamplona", "Navarra", "Plaza del Castillo", 44),
                "Música en directo, DJs y coctelería nocturna",
                LocalTime.of(22, 0), LocalTime.of(4, 30));

        Pub pubZentral = new Pub("Pub Zentral Club",
                new Direccion("Pamplona", "Navarra", "Calle Mercado", 12),
                "Sala de conciertos y sesiones indie/electrónica",
                LocalTime.of(21, 30), LocalTime.of(5, 0));

        // Locales en Tudela, Estella y Tafalla
        Bar barLaCepa = new Bar("Bar La Cepa",
                new Direccion("Tudela", "Navarra", "Calle Herrerías", 14),
                "Vinos de la Ribera y pinchos de verdura fresca");
        barLaCepa.agregarEspecialidad("Alcachofas");
        barLaCepa.agregarEspecialidad("Vinos de Navarra");

        Restaurante restRemigio = new Restaurante("Restaurante Remigio",
                new Direccion("Tudela", "Navarra", "Plaza de los Fueros", 1),
                "Referente en verduras de temporada de la huerta tudelana",
                48.0f, 70, 8);

        Bar barCasanova = new Bar("Bar Casanova",
                new Direccion("Estella", "Navarra", "Plaza Santiago", 6),
                "Ambiente local y tapas calientes junto al Camino");
        barCasanova.agregarEspecialidad("Tortilla");
        barCasanova.agregarEspecialidad("Calamares");

        Restaurante restTubal = new Restaurante("Restaurante Túbal",
                new Direccion("Tafalla", "Navarra", "Plaza de Navarra", 4),
                "Cocina navarra histórica de alta reputación",
                65.0f, 65, 8);

        bs.nuevoLocal(barTxoko);
        bs.nuevoLocal(barGaucho);
        bs.nuevoLocal(barFitero);
        bs.nuevoLocal(restEuropa);
        bs.nuevoLocal(restRodero);
        bs.nuevoLocal(restBaserri);
        bs.nuevoLocal(pubSubsuelo);
        bs.nuevoLocal(pubZentral);
        bs.nuevoLocal(barLaCepa);
        bs.nuevoLocal(restRemigio);
        bs.nuevoLocal(barCasanova);
        bs.nuevoLocal(restTubal);

        // Titularidades
        bs.asociarLocal(barTxoko, dTxoko);
        bs.asociarLocal(barGaucho, dTxoko);
        bs.asociarLocal(barFitero, dTxoko);
        bs.asociarLocal(barCasanova, dTxoko);
        bs.asociarLocal(restEuropa, dEuropa);
        bs.asociarLocal(restRodero, dEuropa);
        bs.asociarLocal(restBaserri, dEuropa);
        bs.asociarLocal(pubSubsuelo, dSubsuelo);
        bs.asociarLocal(pubZentral, dSubsuelo);
        bs.asociarLocal(barLaCepa, dRibera);
        bs.asociarLocal(restRemigio, dRibera);
        bs.asociarLocal(restTubal, dRibera);

        // Reviews auténticas con solapamiento real para filtrado colaborativo + cohortes
        Review r1 = new Review(ana, barGaucho, 5, "Excelente foie a la plancha y atención rápida",
                LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 11));
        bs.nuevaReview(r1);
        bs.nuevaContestacion(new Contestacion(dTxoko, r1, "Muchas gracias por tu visita, Ana",
                LocalDate.of(2026, 9, 12)), r1);

        bs.nuevaReview(new Review(ana, barTxoko, 4, "Muy buenos pintxos de tortilla en la plaza",
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 16)));
        bs.nuevaReview(new Review(ana, restRodero, 5, "Menú degustación impecable",
                LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 6)));
        bs.nuevaReview(new Review(ana, restEuropa, 4, "Producto local de primera categoría",
                LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 13)));

        bs.nuevaReview(new Review(carlos, barGaucho, 5, "Imprescindible en Pamplona por sus pintxos",
                LocalDate.of(2026, 9, 14), LocalDate.of(2026, 9, 14)));
        bs.nuevaReview(new Review(carlos, restEuropa, 4, "Muy buena relación calidad-precio",
                LocalDate.of(2026, 10, 8), LocalDate.of(2026, 10, 9)));
        Review rPub = new Review(carlos, pubSubsuelo, 4, "Gran acústica en el concierto del viernes",
                LocalDate.of(2026, 10, 22), LocalDate.of(2026, 10, 23));
        bs.nuevaReview(rPub);
        bs.nuevaContestacion(new Contestacion(dSubsuelo, rPub, "Gracias por apoyar la música en directo",
                LocalDate.of(2026, 10, 24)), rPub);
        bs.nuevaReview(new Review(carlos, restRemigio, 5, "Alcachofas memorables en Tudela",
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3)));

        bs.nuevaReview(new Review(marta, barTxoko, 4, "Ambiente animado y croquetas caseras",
                LocalDate.of(2026, 10, 16), LocalDate.of(2026, 10, 16)));
        bs.nuevaReview(new Review(marta, restBaserri, 4, "Ideal para cenar en grupo con brasa",
                LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 20)));
        bs.nuevaReview(new Review(marta, barLaCepa, 4, "Verduras muy buenas y vinos navarros",
                LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 4)));

        bs.nuevaReview(new Review(lucia, pubSubsuelo, 5, "Mejor ambiente nocturno del casco viejo",
                LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 26)));
        bs.nuevaReview(new Review(lucia, pubZentral, 5, "Conciertos geniales y buena barra",
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)));
        bs.nuevaReview(new Review(lucia, barCasanova, 4, "Calamares crujientes y trato cercano",
                LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 10)));

        bs.nuevaReview(new Review(pablo, pubSubsuelo, 4, "Muy buena música los sábados",
                LocalDate.of(2026, 10, 28), LocalDate.of(2026, 10, 29)));
        bs.nuevaReview(new Review(pablo, barFitero, 3, "Fritos buenos aunque local pequeño",
                LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 5)));

        Review rRemigio = new Review(javier, restRemigio, 5, "Cocina tradicional de diez en la Ribera",
                LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 4));
        bs.nuevaReview(rRemigio);
        bs.nuevaContestacion(new Contestacion(dRibera, rRemigio, "Un placer recibiros, Javier",
                LocalDate.of(2026, 10, 5)), rRemigio);
        bs.nuevaReview(new Review(javier, restTubal, 5, "Clásico imprescindible de Tafalla",
                LocalDate.of(2026, 11, 8), LocalDate.of(2026, 11, 9)));
        bs.nuevaReview(new Review(javier, barGaucho, 4, "Siempre cumple aunque suele estar lleno",
                LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 13)));

        bs.nuevaReview(new Review(elena, restEuropa, 5, "Servicio impecable y bodega sobresaliente",
                LocalDate.of(2026, 10, 14), LocalDate.of(2026, 10, 15)));
        bs.nuevaReview(new Review(elena, restTubal, 4, "Muy cuidada la materia prima",
                LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 12)));

        Review rRodero = new Review(antonio, restRodero, 5, "Experiencia gastronómica inolvidable",
                LocalDate.of(2026, 10, 18), LocalDate.of(2026, 10, 19));
        bs.nuevaReview(rRodero);
        bs.nuevaContestacion(new Contestacion(dEuropa, rRodero, "Agradecemos enormemente sus palabras, Antonio",
                LocalDate.of(2026, 10, 20)), rRodero);
        bs.nuevaReview(new Review(antonio, barLaCepa, 4, "Trato amable y buenos vinos",
                LocalDate.of(2026, 11, 14), LocalDate.of(2026, 11, 15)));

        // Casos anómalos / sospechosos para el Sistema Experto Antifraude:
        // 1) Cuenta sintética fakeUser_1 (dispara R01 + R03 en Bar Gaucho)
        bs.nuevaReview(new Review(fakeBot, barGaucho, 0, "Review generada por administrador",
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20)));

        // 2) Ráfaga de review-bombing en 3 locales el mismo día con texto pobre (dispara R02 + R03/R05)
        LocalDate diaRafaga = LocalDate.of(2026, 11, 22);
        bs.nuevaReview(new Review(bomber, restRodero, 0, "malo", diaRafaga, diaRafaga));
        bs.nuevaReview(new Review(bomber, restEuropa, 0, "fatal", diaRafaga, diaRafaga));
        bs.nuevaReview(new Review(bomber, barFitero, 5, "top", diaRafaga, diaRafaga));

        // 3) Anomalía temporal (visita hace más de 120 días respecto a publicación)
        bs.nuevaReview(new Review(pablo, barCasanova, 5, "Gran recuerdo de verano",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 11, 15)));

        // Reservas futuras válidas (incluyendo un conflicto geográfico de marta el mismo día para R06)
        LocalDate fechaReserva1 = LocalDate.now().plusDays(4);
        LocalDate fechaReserva2 = LocalDate.now().plusDays(7);
        bs.nuevaReserva(ana, restRodero, fechaReserva1, LocalTime.of(21, 0));
        bs.nuevaReserva(carlos, restEuropa, fechaReserva1, LocalTime.of(21, 30));
        bs.nuevaReserva(diego, barTxoko, fechaReserva2, LocalTime.of(20, 0)); // Da señal implícita de contenido a diego
        bs.nuevaReserva(javier, restTubal, fechaReserva2, LocalTime.of(14, 0));

        // Conflicto geográfico/horario para R06: marta reserva en Pamplona y Tudela con 30 min de diferencia
        bs.nuevaReserva(marta, restBaserri, fechaReserva1, LocalTime.of(21, 0));
        bs.nuevaReserva(marta, restRemigio, fechaReserva1, LocalTime.of(21, 30));

        return bs;
    }
}
