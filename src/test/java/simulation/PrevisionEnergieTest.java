package simulation;

import commun.JeuDeTest;
import equipements.Cogeneration;
import equipements.LaveLinge;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reseau.ZoneReseau;

import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.*;

class PrevisionEnergieTest {

    private final ZoneReseau zone = JeuDeTest.zone(100);
    private final GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(zone,
            new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))), PasDeTemps.HEURE, MIDI);
    private final PrevisionEnergie prevision = new PrevisionEnergie(gestionnaire);
    private final MembreCommunaute membre = JeuDeTest.membre(0);

    /** Le membre fait tourner un lave-linge de 2 kW pendant une heure, à 15 h le premier jour seulement. */
    @BeforeEach
    void setUp() {
        LaveLinge laveLinge = new LaveLinge("Lave-linge", zone, 2, 1);
        laveLinge.programmerCycle(MIDI.plusHours(3), MIDI.plusHours(3));
        membre.ajouterEquipement(laveLinge);
        gestionnaire.ajouterMembre(membre);
    }

    private void avancer(int heures) {
        for (int i = 0; i < heures; i++) {
            gestionnaire.simuler();
        }
    }

    @Test
    void laPrevisionEstLaMoyenneDesJoursALaMemeHeure() {
        avancer(24);
        List<PrevisionHoraire> apresUnJour = prevision.prevoir(membre);
        assertEquals(24, apresUnJour.size());
        assertEquals(MIDI.plusDays(1), apresUnJour.getFirst().instant());
        assertEquals(2, apresUnJour.get(3).consommation(), DELTA);
        assertEquals(-2, apresUnJour.get(3).solde(), DELTA);
        assertEquals(0, apresUnJour.get(4).consommation(), DELTA);

        avancer(24); // rien le deuxième jour : (2 + 0) / 2 = 1
        assertEquals(1, prevision.prevoir(membre).get(3).consommation(), DELTA);
    }

    @Test
    void laPrevisionCommenceALHeureCouranteEtPasseMinuit() {
        avancer(26); // il est 14 h le deuxième jour
        List<PrevisionHoraire> heures = prevision.prevoir(membre);

        assertEquals(MIDI.plusHours(26), heures.getFirst().instant());
        assertEquals(2, heures.get(1).consommation(), DELTA); // 15 h
        assertEquals(MIDI.plusHours(49), heures.getLast().instant());
    }

    @Test
    void laCommunauteEstLaSommeDesMembres() {
        MembreCommunaute producteur = JeuDeTest.membre(0);
        Cogeneration cogeneration = new Cogeneration("Cogénération", zone, 5);
        cogeneration.activer();
        producteur.ajouterEquipement(cogeneration);
        gestionnaire.ajouterMembre(producteur);
        avancer(24);

        PrevisionHoraire quinzeHeures = prevision.prevoirCommunaute().get(3);
        assertEquals(5, quinzeHeures.production(), DELTA);
        assertEquals(2, quinzeHeures.consommation(), DELTA);
        assertEquals(3, quinzeHeures.solde(), DELTA);
    }

    @Test
    void ilFautUnJourDHistoriquePourChaqueMembre() {
        assertThrows(IllegalArgumentException.class, () -> new PrevisionEnergie(null));
        avancer(23);
        assertThrows(IllegalArgumentException.class, () -> prevision.prevoir(membre));
        avancer(1);
        assertDoesNotThrow(() -> prevision.prevoir(membre));

        gestionnaire.ajouterMembre(JeuDeTest.membre(0)); // il vient d'arriver
        assertThrows(IllegalArgumentException.class, prevision::prevoirCommunaute);
    }

    @Test
    void uneCommunauteVideNaPasDePrevision() {
        GestionnaireCommunaute vide = new GestionnaireCommunaute(zone,
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))), PasDeTemps.HEURE, MIDI);
        assertThrows(IllegalArgumentException.class, () -> new PrevisionEnergie(vide).prevoirCommunaute());
    }
}
