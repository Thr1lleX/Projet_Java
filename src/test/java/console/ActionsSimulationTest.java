package console;

import contrats.ContratFixe;
import org.junit.jupiter.api.Test;
import simulation.PasDeTemps;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests des actions de simulation et de marché, en général sur le scénario de démonstration. */
class ActionsSimulationTest {

    private static final ActionMenu HEURE = new ActionAvancer(PasDeTemps.HEURE);
    private static final ActionMenu JOUR = new ActionAvancer(PasDeTemps.JOUR);

    private final Session session = new Session();

    private String executer(ActionMenu action, String... reponses) {
        return ConsoleDeTest.executer(action, session, reponses);
    }

    /** À midi la maison solaire a trop d'énergie et l'atelier en manque. */
    private void avancerJusquaMidi() {
        for (int heure = 0; heure < 12; heure++) {
            session.avancerUneHeure();
        }
    }

    /** Une partie entière jouée depuis le menu, comme le ferait un utilisateur. */
    @Test
    void communauteCreeeALaMainPuisSimuleeUnJour() {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        new MenuPrincipal(session, ConsoleDeTest.saisie(ecran,
                "1", "", "", "0", "1", "0,20", "", "", "", "",          // communauté sans pertes, à 0,20 €/kWh
                "2", "Alice", "1", "", "", "", "3", "", "", "", "2",    // contrat communautaire, 0,15 €/kWh
                "2", "Bob", "1", "", "", "", "1", "", "", "", "2",      // contrat fixe, 0,25 €/kWh
                "3", "1", "3", "", "4",                                 // Alice : hydrolienne de 4 kW
                "3", "2", "4", "", "", "2",                             // Bob : cogénération à l'arrêt
                "3", "2", "9", "", "", "", "", "", "", "0,5", "1",      // Bob : pompe à chaleur en marche
                "7",                                                    // un jour
                "8", "1", "1", "0,01", "0,18",                          // Alice vend 0,01 kWh
                "6", "9", "11", "2", "13", "0"),                        // une heure, puis consultations
                MenuPrincipal.actionsParDefaut()).lancer();

        String affichage = ecran.toString(StandardCharsets.UTF_8);
        assertEquals(25, session.getGestionnaire().getHistBilans().size());
        assertFalse(affichage.contains("Erreur"), affichage);
        assertTrue(affichage.contains("Offre enregistrée"));
        assertTrue(affichage.contains("Alice -> Bob"));
        assertTrue(affichage.contains("0,200 €/kWh"));
        assertTrue(affichage.contains("Autoconsommation collective"));
        double soldeAlice = session.getGestionnaire().getMembres().getFirst().getSolde();
        assertTrue(soldeAlice > 20);
        assertTrue(affichage.contains("Alice : solde " + Affichage.euros(soldeAlice)));
    }

    @Test
    void uneOffreTropGrandeEstSignaleeALaSaisiePuisRefusee() {
        avancerJusquaMidi();

        String saisie = executer(new ActionPasserOffre(), "1", "1", "500", "");
        assertTrue(saisie.contains("Attention"));
        assertTrue(executer(new ActionConsulterMembres()).contains("Offre en attente : vente de 500,00 kWh"));

        assertTrue(executer(HEURE).contains("Offre refusée : Maison solaire, vente de 500,00 kWh"));
        assertFalse(executer(new ActionConsulterMembres()).contains("Offre en attente"));
    }

    @Test
    void laQuantiteProposeeTientCompteDesOffresDejaPassees() {
        avancerJusquaMidi();

        // La réponse vide prend la quantité proposée, c'est-à-dire tout le disponible au centième près.
        assertFalse(executer(new ActionPasserOffre(), "1", "1", "", "").contains("Attention"));
        assertTrue(executer(new ActionPasserOffre(), "1", "1", "1", "")
                .contains("d'après l'heure précédente : 0,0"));
    }

    @Test
    void uneOffreAvantLaPremiereHeureNaPasDeDisponible() {
        assertTrue(executer(new ActionPasserOffre(), "3", "2", "0,5", "").contains("inconnue"));
        assertFalse(executer(HEURE).contains("Offre refusée"));
    }

    @Test
    void unContratExpireBloqueLoffreEtApparaitDansLesAlertes() {
        session.getGestionnaire().getMembres().get(2).setContrat(
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 14), 0.25));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> executer(new ActionPasserOffre(), "3"));
        assertTrue(e.getMessage().contains("Atelier"));

        executer(JOUR);
        String alertes = executer(new ActionAlertes());
        assertTrue(alertes.contains("contrat en défaut"));
        assertTrue(alertes.contains("contrat non valide : Atelier"));
        assertTrue(executer(new ActionConsulterMembres()).contains("EXPIRÉ"));
    }

    @Test
    void lesHistoriquesSeLimitentAuxVingtQuatreDernieresHeures() {
        executer(JOUR);
        executer(HEURE);

        assertFalse(executer(new ActionHistoriqueMembre(), "1", "1").contains("2026-06-15 00 h"));
        assertTrue(executer(new ActionHistoriqueMembre(), "1", "2").contains("2026-06-15 00 h"));
    }

    @Test
    void lesConsultationsSansHeureSimuleeRestentLisibles() {
        assertTrue(executer(new ActionHistoriqueMembre(), "1").contains("Aucune heure"));
        assertTrue(executer(new ActionTransactions()).contains("Aucune transaction"));
        assertTrue(executer(new ActionAlertes()).contains("Aucune alerte"));
        assertTrue(executer(new ActionIndicateurs()).contains("Aucune heure"));
    }

    @Test
    void lesNombresSontLisibles() {
        assertEquals("0,00", Affichage.nombre(-1e-12));
        assertEquals("-1,24", Affichage.nombre(-1.239));
        assertEquals(List.of("vente", "achat"),
                List.of(marche.TypeOffre.values()).stream().map(Affichage::sens).toList());
    }
}
