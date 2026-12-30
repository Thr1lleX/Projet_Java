package simulation;

import contrats.ContratFixe;
import equipements.SourceConsommation;
import equipements.SourceProduction;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import marche.StatutTransaction;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vérifie le passage des résultats énergétiques du gestionnaire jusqu'au marché et aux indicateurs. */
class IntegrationSimulationTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);
    private static final double DELTA = 1e-9;

    private Scenario scenario() {
        ZoneReseau zone = new ZoneReseau(10, 0,
                new ConditionsEnvironnementales(0, 0, 20));
        GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(
                zone,
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))),
                PasDeTemps.HEURE,
                INSTANT);
        MembreCommunaute vendeur = membre(zone, 0.10);
        MembreCommunaute acheteur = membre(zone, 0.30);
        vendeur.ajouterEquipement(new ProductionFixe(zone, 5));
        acheteur.ajouterEquipement(new ConsommationFixe(zone, 3));
        gestionnaire.ajouterMembre(vendeur);
        gestionnaire.ajouterMembre(acheteur);
        return new Scenario(gestionnaire, vendeur, acheteur);
    }

    private MembreCommunaute membre(ZoneReseau zone, double tarif) {
        return new ProsommateurResidentiel(
                new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), tarif),
                0, 1);
    }

    @Test
    void leBilanProduitParLeGestionnaireEstConsommeParLEtapeDeMarche() {
        Scenario scenario = scenario();
        scenario.gestionnaire().simuler();

        BilanHoraire bilan = scenario.gestionnaire().getHistBilans().getFirst();
        ResultatMarcheHoraire resultat = scenario.gestionnaire().getHistResultats().getFirst();

        assertEquals(INSTANT, bilan.getInstant());
        assertEquals(new BilanMembre(5, 0, 0, 0, 5),
                bilan.getBilansParMembre().get(scenario.vendeur()));
        assertEquals(new BilanMembre(0, 3, 0, 0, -3),
                bilan.getBilansParMembre().get(scenario.acheteur()));
        assertEquals(INSTANT, resultat.getInstant());
        assertEquals(1, resultat.getTransactions().size());
        assertEquals(StatutTransaction.EXECUTEE, resultat.getTransactions().getFirst().getStatut());
        assertEquals(3, resultat.getTransactions().getFirst().getQuantite(), DELTA);
        assertEquals(2, resultat.getExcedentsNonVendus().get(scenario.vendeur()), DELTA);
        assertTrue(resultat.getDeficitsNonCouverts().isEmpty());
        assertEquals(0.60, scenario.vendeur().getSolde(), DELTA);
        assertEquals(-0.60, scenario.acheteur().getSolde(), DELTA);
    }

    @Test
    void lesIndicateursLisentLesBilansEtTransactionsDeCetteSimulation() {
        Scenario scenario = scenario();
        scenario.gestionnaire().simuler();

        IndicateursPerformance indicateurs = new IndicateursPerformance(scenario.gestionnaire());

        assertEquals(1.0, indicateurs.getTauxAutoconsommationCollective(), DELTA);
        assertEquals(0.60, indicateurs.getEconomiesParMembre().get(scenario.vendeur()), DELTA);
        assertEquals(0.30, indicateurs.getEconomiesParMembre().get(scenario.acheteur()), DELTA);
        assertEquals(0.90, indicateurs.getEconomiesCommunaute(), DELTA);
        assertEquals(1, scenario.gestionnaire().getHistBilans().size());
        assertEquals(1, scenario.gestionnaire().getHistResultats().size());
    }

    private record Scenario(
            GestionnaireCommunaute gestionnaire,
            MembreCommunaute vendeur,
            MembreCommunaute acheteur) {
    }

    private static final class ProductionFixe extends SourceProduction {
        private final double puissance;

        private ProductionFixe(ZoneReseau zone, double puissance) {
            super("Production fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKw(LocalDateTime instant) {
            return puissance;
        }
    }

    private static final class ConsommationFixe extends SourceConsommation {
        private final double puissance;

        private ConsommationFixe(ZoneReseau zone, double puissance) {
            super("Consommation fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKwConso(LocalDateTime instant) {
            return puissance;
        }

        @Override
        public double besoinEnergie() {
            return puissance;
        }
    }
}
