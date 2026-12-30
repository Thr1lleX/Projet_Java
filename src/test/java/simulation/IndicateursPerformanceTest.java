package simulation;

import contrats.ContratFixe;
import equipements.LaveLinge;
import equipements.PanneauSolaire;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IndicateursPerformanceTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);
    private static final double DELTA = 1e-9;

    private MembreCommunaute membre(double tarif, Position position) {
        return new ProsommateurResidentiel(position,
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), tarif),
                0, 1);
    }

    private GestionnaireCommunaute gestionnaire() {
        ZoneReseau zone = new ZoneReseau(100, 0,
                new ConditionsEnvironnementales(1000, 0, 20));
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        return new GestionnaireCommunaute(zone, new EtapeMarche(marche), PasDeTemps.HEURE, INSTANT);
    }

    @Test
    void gestionnaireNullEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new IndicateursPerformance(null));
    }

    @Test
    void aucunHistoriqueDonneDesIndicateursNuls() {
        GestionnaireCommunaute gestionnaire = gestionnaire();
        MembreCommunaute membre = membre(0.30, new Position(0, 0));
        gestionnaire.ajouterMembre(membre);

        IndicateursPerformance indicateurs = new IndicateursPerformance(gestionnaire);

        assertEquals(0.0, indicateurs.getTauxAutoconsommationCollective(), DELTA);
        assertEquals(Map.of(membre, 0.0), indicateurs.getEconomiesParMembre());
        assertEquals(0.0, indicateurs.getEconomiesCommunaute(), DELTA);
        assertThrows(UnsupportedOperationException.class,
                () -> indicateurs.getEconomiesParMembre().put(membre, 1.0));
    }

    @Test
    void calculeLeTauxEtLesGainsDesTransactionsExecutees() {
        GestionnaireCommunaute gestionnaire = gestionnaire();
        MembreCommunaute vendeur = membre(0.10, new Position(0, 0));
        MembreCommunaute acheteur = membre(0.30, new Position(1, 0));
        vendeur.ajouterEquipement(new PanneauSolaire("Panneau", gestionnaire.getZoneReseau(), 3, 3, 1));
        LaveLinge laveLinge = new LaveLinge("Lave-linge", gestionnaire.getZoneReseau(), 2, 1);
        laveLinge.programmerCycle(INSTANT, INSTANT);
        acheteur.ajouterEquipement(laveLinge);
        gestionnaire.ajouterMembre(vendeur);
        gestionnaire.ajouterMembre(acheteur);

        gestionnaire.simuler();
        IndicateursPerformance indicateurs = new IndicateursPerformance(gestionnaire);

        assertEquals(1.0, indicateurs.getTauxAutoconsommationCollective(), DELTA);
        assertEquals(0.40, indicateurs.getEconomiesParMembre().get(vendeur), DELTA);
        assertEquals(0.20, indicateurs.getEconomiesParMembre().get(acheteur), DELTA);
        assertEquals(0.60, indicateurs.getEconomiesCommunaute(), DELTA);
        assertTrue(gestionnaire.getHistResultats().getFirst().getDeficitsNonCouverts().isEmpty());
    }
}
