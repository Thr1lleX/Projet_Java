package simulation;

import commun.JeuDeTest;
import marche.StatutTransaction;
import marche.Transaction;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Test d'intégration : trois membres pendant 24 h, de la météo jusqu'au marché. */
class ScenarioDemonstrationTest {

    private static final LocalDateTime DEBUT = ScenarioDemonstration.DEBUT;

    private ScenarioDemonstration scenario;
    private GestionnaireCommunaute gestionnaire;

    @BeforeEach
    void preparer() {
        scenario = new ScenarioDemonstration();
        gestionnaire = scenario.getGestionnaire();
    }

    private BilanHoraire bilan(int heure) {
        return gestionnaire.getHistBilans().get(heure);
    }

    private List<Transaction> executees() {
        return gestionnaire.getHistResultats().stream()
                .flatMap(resultat -> resultat.getTransactions().stream())
                .filter(t -> t.getStatut() == StatutTransaction.EXECUTEE)
                .toList();
    }

    @Test
    void uneJourneeProduitUnBilanEtUnResultatParHeure() {
        scenario.simulerJournee();

        assertEquals(24, gestionnaire.getHistBilans().size());
        assertEquals(24, gestionnaire.getHistResultats().size());
        assertEquals(DEBUT.plusDays(1), gestionnaire.getInstantCourant());
    }

    @Test
    void lesEchangesDeplacentLArgentSansEnCreer() {
        double avant = gestionnaire.getMembres().stream().mapToDouble(MembreCommunaute::getSolde).sum();
        double soldeMaison = scenario.getMaisonSolaire().getSolde();

        scenario.simulerJournee();

        double apres = gestionnaire.getMembres().stream().mapToDouble(MembreCommunaute::getSolde).sum();
        assertEquals(avant, apres, JeuDeTest.DELTA);
        assertTrue(scenario.getMaisonSolaire().getSolde() > soldeMaison);
    }

    @Test
    void laMaisonSolaireVendAuxDeuxAutresMembresEnJournee() {
        scenario.simulerJournee();

        assertFalse(executees().isEmpty());
        for (Transaction t : executees()) {
            assertEquals(scenario.getMaisonSolaire(), t.getVendeur());
            int heure = t.getHorodatage().getHour();
            assertTrue(heure >= 7 && heure < 18, "vente à " + heure + " h");
        }
        assertTrue(executees().stream().anyMatch(t -> t.getAcheteur().equals(scenario.getFamille())));
        assertTrue(executees().stream().anyMatch(t -> t.getAcheteur().equals(scenario.getAtelier())));
    }

    @Test
    void laBatterieDuQuartierSeChargeAMidiEtSeVideLeSoir() {
        scenario.simulerJournee();

        assertTrue(bilan(12).getChargeCommunautaire() > 0);
        assertEquals(0, bilan(12).getDechargeCommunautaire(), JeuDeTest.DELTA);
        assertTrue(bilan(19).getDechargeCommunautaire() > 0);
        assertEquals(0, bilan(19).getChargeCommunautaire(), JeuDeTest.DELTA);
    }

    @Test
    void leLaveLingeEviteLaPointeDuSoir() {
        scenario.simulerJournee();

        double a19h = scenario.getFamille().getHistConso().get(DEBUT.withHour(19));
        double a21h = scenario.getFamille().getHistConso().get(DEBUT.withHour(21));
        assertEquals(2, a21h - a19h, 0.1); // cycle de 2 kWh, au chauffe-eau près
    }

    @Test
    void laVoitureGardeSaReserveEtNAgitQueBranchee() {
        double reserve = scenario.getVoiture().getReserveMin();
        for (int heure = 0; heure < 24; heure++) {
            double avant = scenario.getVoiture().getEtatCharge();
            scenario.simulerHeure();
            double apres = scenario.getVoiture().getEtatCharge();

            boolean absente = heure >= 8 && heure < 18;
            assertEquals(!absente, scenario.getVoiture().estActif(), heure + " h");
            assertTrue(apres >= reserve - JeuDeTest.DELTA, heure + " h");
            if (absente) {
                assertEquals(avant, apres, JeuDeTest.DELTA, heure + " h");
            }
        }
        double injectionDuSoir = bilan(19).getBilansParMembre().get(scenario.getFamille()).decharge();
        assertTrue(injectionDuSoir > 0);
    }

    @Test
    void laVoitureRepartLeLendemain() {
        scenario.simulerJournee();
        for (int heure = 0; heure <= 8; heure++) {
            scenario.simulerHeure();
        }

        assertFalse(scenario.getVoiture().estActif());
    }

    @Test
    void leReseauNEstJamaisSature() {
        scenario.simulerJournee();

        assertTrue(gestionnaire.getZoneReseau().getAlertes().isEmpty());
    }
}
