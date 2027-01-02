package simulation;

import equipements.Batterie;
import equipements.LaveLinge;
import equipements.PanneauSolaire;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import commun.JeuDeTest;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Un équipement en panne reste chez son membre, mais la simulation fait comme s'il n'existait pas. */
class PanneEquipementTest {

    private GestionnaireCommunaute gestionnaire;
    private MembreCommunaute membre;
    private PanneauSolaire panneau;
    private Batterie batterie;
    private LaveLinge laveLinge;

    @BeforeEach
    void creerUneMaison() {
        ZoneReseau zone = new ZoneReseau(100, 0, new ConditionsEnvironnementales(1000, 0, 20));
        gestionnaire = new GestionnaireCommunaute(zone,
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))), PasDeTemps.HEURE, MIDI);
        membre = JeuDeTest.membre(100);
        panneau = new PanneauSolaire("Panneau", zone, 3, 3, 1); // 3 kWh par heure
        batterie = new Batterie("Batterie", zone, 10, 0, 1, 1); // prend 1 kWh par heure
        laveLinge = new LaveLinge("Lave-linge", zone, 1, 2); // 1 kWh par heure
        laveLinge.programmerCycle(MIDI, MIDI);
        membre.ajouterEquipement(panneau);
        membre.ajouterEquipement(batterie);
        membre.ajouterEquipement(laveLinge);
        gestionnaire.ajouterMembre(membre);
    }

    private BilanMembre simulerUneHeure() {
        gestionnaire.simuler();
        return gestionnaire.getHistBilans().getLast().getBilansParMembre().get(membre);
    }

    @Test
    void sansPanneToutFonctionne() {
        BilanMembre bilan = simulerUneHeure();

        assertFalse(panneau.estEnPanne());
        assertEquals(3, bilan.production(), DELTA);
        assertEquals(1, bilan.consommation(), DELTA);
        assertEquals(1, bilan.charge(), DELTA);
    }

    @Test
    void unPanneauEnPanneNeProduitPlusPuisRepart() {
        panneau.setEnPanne(true);
        assertEquals(0, simulerUneHeure().production(), DELTA);
        assertTrue(membre.getEquipements().contains(panneau));

        panneau.setEnPanne(false);
        assertEquals(3, simulerUneHeure().production(), DELTA);
    }

    @Test
    void unAppareilEnPanneNeConsommePlus() {
        laveLinge.setEnPanne(true);
        assertEquals(0, simulerUneHeure().consommation(), DELTA);
    }

    @Test
    void uneBatterieEnPanneGardeSaCharge() {
        simulerUneHeure();
        batterie.setEnPanne(true);

        assertEquals(0, simulerUneHeure().charge(), DELTA);
        assertEquals(1, batterie.getEtatCharge(), DELTA);
        assertEquals(List.of(panneau), membre.getEquipementsParType(PanneauSolaire.class));
    }
}
