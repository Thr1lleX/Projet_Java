package simulation;

import commun.JeuDeTest;
import contrats.Contrat;
import contrats.ContratFixe;
import contrats.ContratVariable;
import equipements.LaveLinge;
import equipements.SourceProduction;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Décalage des appareils programmables par le gestionnaire, sur une journée simulée à
 * partir de midi. Lave-linge de 2 kW, cycle d'une heure. Avec le contrat variable, le
 * prix est multiplié par 1,3 de 18 h à 21 h et par 0,8 de minuit à 6 h.
 */
class DecalageAppareilsTest {

    private static final LocalDateTime MIDI = JeuDeTest.MIDI;
    private static final LocalDateTime H13 = MIDI.plusHours(1);
    private static final LocalDateTime H19 = MIDI.plusHours(7);
    private static final LocalDateTime H21 = MIDI.plusHours(9);
    private static final LocalDateTime MINUIT = MIDI.plusHours(12);
    private static final LocalDate DEBUT_CONTRAT = LocalDate.of(2026, 1, 1);

    private final ZoneReseau zone = JeuDeTest.zone(100);
    private final LaveLinge laveLinge = new LaveLinge("Lave-linge", zone, 2, 1);

    private static Contrat variable() {
        return new ContratVariable(DEBUT_CONTRAT, LocalDate.of(2026, 12, 31), 0.20);
    }

    /** Source de puissance constante. */
    private static final class SourceFixe extends SourceProduction {
        private final double puissance;

        SourceFixe(ZoneReseau zone, double puissance) {
            super("Source fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKw(LocalDateTime instant) {
            return puissance;
        }
    }

    /** Simule 24 h et vérifie que l'unique cycle d'une heure a lieu à l'heure attendue. */
    private void verifierDepart(LocalDateTime attendu, Contrat contrat, double production) {
        MembreCommunaute membre = new ProsommateurResidentiel(new Position(0, 0), contrat, 0, 2);
        membre.ajouterEquipement(laveLinge);
        if (production > 0) {
            membre.ajouterEquipement(new SourceFixe(zone, production));
        }
        GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(zone,
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))), PasDeTemps.JOUR, MIDI);
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        List<LocalDateTime> departs = membre.getHistConso().entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(Map.Entry::getKey)
                .toList();
        assertEquals(List.of(attendu), departs);
    }

    @Test
    void lePicDuSoirEstEvite() {
        laveLinge.programmerCycle(H19, MIDI.plusHours(11));
        verifierDepart(H21, variable(), 0);
    }

    @Test
    void leCreneauLeMoinsCherEstChoisiEtNonLePremierMoinsCher() {
        laveLinge.programmerCycle(H19, MIDI.plusHours(14));
        verifierDepart(MINUIT, variable(), 0);
    }

    @Test
    void lHeureLimiteEstUnCreneauPossible() {
        laveLinge.programmerCycle(H19, H21);
        verifierDepart(H21, variable(), 0);
    }

    @Test
    void sansCreneauMoinsCherLeCycleDemarreCommePrevu() {
        laveLinge.programmerCycle(H19, MIDI.plusHours(8));
        verifierDepart(H19, variable(), 0);
    }

    @Test
    void unContratFixeNeDecaleJamais() {
        laveLinge.programmerCycle(H19, MIDI.plusHours(14));
        verifierDepart(H19, JeuDeTest.contratValide(), 0);
    }

    @Test
    void sansHeureLimiteLeCycleNEstPasDecale() {
        laveLinge.reprogrammer(H19);
        verifierDepart(H19, variable(), 0);
    }

    @Test
    void uneProductionSuffisanteEstUtiliseeToutDeSuite() {
        laveLinge.programmerCycle(H13, MIDI.plusHours(14));
        verifierDepart(H13, variable(), 2);
    }

    @Test
    void uneProductionInsuffisanteNEmpechePasLeDecalage() {
        laveLinge.programmerCycle(H13, MIDI.plusHours(14));
        verifierDepart(MINUIT, variable(), 1);
    }

    @Test
    void unContratExpireNeDecalePasEtNInterromptPasLaSimulation() {
        laveLinge.programmerCycle(H19, MIDI.plusHours(14));
        verifierDepart(H19, new ContratFixe(DEBUT_CONTRAT, LocalDate.of(2026, 5, 31), 0.20), 0);
    }
}
