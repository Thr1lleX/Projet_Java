package console;

import commun.JeuDeTest;
import equipements.VehiculeElectriqueV2G;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import org.junit.jupiter.api.Test;
import simulation.EtapeMarche;
import simulation.GestionnaireCommunaute;
import simulation.PasDeTemps;
import simulation.ScenarioDemonstration;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    private final Session session = new Session();

    private static GestionnaireCommunaute communauteVide(PasDeTemps pas) {
        return new GestionnaireCommunaute(JeuDeTest.zone(10),
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))), pas, JeuDeTest.MIDI);
    }

    @Test
    void demarreSurLeScenarioAvecTroisNomsDifferents() {
        Set<String> noms = new HashSet<>();
        for (MembreCommunaute membre : session.getGestionnaire().getMembres()) {
            noms.add(session.getNom(membre));
        }
        assertEquals(3, noms.size());
        assertEquals(ScenarioDemonstration.DEBUT, session.getGestionnaire().getInstantCourant());
    }

    @Test
    void avancerRebrancheLaVoitureDuScenario() {
        ScenarioDemonstration attendu = new ScenarioDemonstration();
        attendu.simulerJournee();

        for (int heure = 0; heure < 24; heure++) {
            session.avancerUneHeure();
        }

        VehiculeElectriqueV2G voiture = session.getGestionnaire().getMembres().stream()
                .flatMap(m -> m.getEquipementsParType(VehiculeElectriqueV2G.class).stream())
                .findFirst().orElseThrow();
        assertEquals(attendu.getVoiture().getEtatCharge(), voiture.getEtatCharge(), JeuDeTest.DELTA);
        assertEquals(attendu.getVoiture().getInstantProgramme(), voiture.getInstantProgramme());
    }

    @Test
    void demarrerRemplaceLaSimulationEtOublieLesAnciensMembres() {
        MembreCommunaute ancien = session.getGestionnaire().getMembres().getFirst();
        GestionnaireCommunaute vide = communauteVide(PasDeTemps.HEURE);

        session.demarrer(vide);
        session.avancerUneHeure();

        assertSame(vide, session.getGestionnaire());
        assertEquals(JeuDeTest.MIDI.plusHours(1), vide.getInstantCourant());
        assertThrows(IllegalArgumentException.class, () -> session.getNom(ancien));
    }

    @Test
    void demarrerRefuseUnGestionnaireInadapteEtGardeLaSimulation() {
        GestionnaireCommunaute avant = session.getGestionnaire();
        GestionnaireCommunaute dejaPeuple = communauteVide(PasDeTemps.HEURE);
        dejaPeuple.ajouterMembre(JeuDeTest.membre(0));

        assertThrows(IllegalArgumentException.class, () -> session.demarrer(null));
        assertThrows(IllegalArgumentException.class, () -> session.demarrer(dejaPeuple));
        assertThrows(IllegalArgumentException.class,
                () -> session.demarrer(communauteVide(PasDeTemps.JOUR)));
        assertSame(avant, session.getGestionnaire());
    }

    @Test
    void ajouterMembreLenregistreAvecSonNom() {
        session.demarrer(communauteVide(PasDeTemps.HEURE));
        MembreCommunaute membre = JeuDeTest.membre(0);

        session.ajouterMembre("Alice", membre);

        assertEquals("Alice", session.getNom(membre));
        assertTrue(session.getGestionnaire().getMembres().contains(membre));
    }

    @Test
    void ajouterMembreRefuseSansRienAjouter() {
        session.demarrer(communauteVide(PasDeTemps.HEURE));
        MembreCommunaute alice = JeuDeTest.membre(0);
        session.ajouterMembre("Alice", alice);

        assertThrows(IllegalArgumentException.class, () -> session.ajouterMembre(null, JeuDeTest.membre(0)));
        assertThrows(IllegalArgumentException.class, () -> session.ajouterMembre(" ", JeuDeTest.membre(0)));
        assertThrows(IllegalArgumentException.class, () -> session.ajouterMembre("Alice", JeuDeTest.membre(0)));
        assertThrows(IllegalArgumentException.class, () -> session.ajouterMembre("Bob", null));
        assertThrows(IllegalArgumentException.class, () -> session.ajouterMembre("Bob", alice));

        assertEquals(1, session.getGestionnaire().getMembres().size());
        assertEquals("Alice", session.getNom(alice));
    }

    @Test
    void chargerScenarioRepartDuDebut() {
        session.avancerUneHeure();
        session.chargerScenario();

        assertEquals(ScenarioDemonstration.DEBUT, session.getGestionnaire().getInstantCourant());
        assertEquals(3, session.getGestionnaire().getMembres().size());
    }
}
