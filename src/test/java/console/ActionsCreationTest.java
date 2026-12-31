package console;

import contrats.ContratFixe;
import contrats.ContratVariable;
import equipements.Equipement;
import equipements.LaveLinge;
import equipements.VehiculeElectriqueV2G;
import interfaces.Pilotable;
import marche.EnchereMeilleurPrix;
import marche.TarificationDynamique;
import membres.MembreCommunaute;
import membres.ProsommateurProfessionnel;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import simulation.GestionnaireCommunaute;
import simulation.PasDeTemps;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests des actions qui créent la communauté, ses membres et leurs équipements. */
class ActionsCreationTest {

    private static final double DELTA = 1e-6;

    private final Session session = new Session();

    /** Chaque test commence le 1er mars 2026 avec Alice comme seul membre. */
    @BeforeEach
    void creerCommunauteEtAlice() {
        ConsoleDeTest.executer(new ActionNouvelleCommunaute(), session,
                "2026-03-01", "20", "0,05", "2", "500", "8", "10", "4");
        ConsoleDeTest.executer(new ActionAjouterMembre(), session,
                "Alice", "1", "1", "2", "", "1", "", "", "", "3");
    }

    private MembreCommunaute membre(int index) {
        return session.getGestionnaire().getMembres().get(index);
    }

    private String ajouterEquipement(TypeEquipement type, String... reponses) {
        String debut = "1\n" + (type.ordinal() + 1) + "\n";
        return ConsoleDeTest.executer(new ActionAjouterEquipement(), session,
                debut + String.join("\n", reponses));
    }

    @Test
    void nouvelleCommunauteReprendLesValeursSaisies() {
        GestionnaireCommunaute gestionnaire = session.getGestionnaire();
        assertEquals(LocalDateTime.of(2026, 3, 1, 0, 0), gestionnaire.getInstantCourant());
        assertEquals(20, gestionnaire.getZoneReseau().getCapaciteMaxTransit(), DELTA);
        assertEquals(0.05, gestionnaire.getZoneReseau().getCoefPertes(), DELTA);

        ConsoleDeTest.executer(new ActionAvancer(PasDeTemps.HEURE), session);
        assertEquals(8, gestionnaire.getZoneReseau().getFacteursEnvironnementaux().getVitesseVent(), DELTA);
    }

    @Test
    void chaqueTarificationCreeSaStrategie() {
        Saisie saisie = ConsoleDeTest.saisie(new ByteArrayOutputStream(), "0,12", "");
        assertEquals(0.12, TypeTarification.PRIX_FIXE.creer(saisie)
                .calculerPrix(List.of(), List.of(), null, session.getGestionnaire().getInstantCourant()), DELTA);
        assertInstanceOf(EnchereMeilleurPrix.class, TypeTarification.ENCHERE.creer(saisie));
        assertInstanceOf(TarificationDynamique.class, TypeTarification.DYNAMIQUE.creer(saisie));
    }

    @Test
    void ajouterMembreCreeLeProfilEtLeContrat() {
        ConsoleDeTest.executer(new ActionAjouterMembre(), session,
                "Alice", "Atelier", "2", "", "", "-100", "2", "0,3", "", "2026-02-01", "2026-04-01", "50");

        MembreCommunaute alice = membre(0);
        assertInstanceOf(ProsommateurResidentiel.class, alice);
        assertEquals("Alice", session.getNom(alice));
        assertEquals(2, alice.getPosition().getY(), DELTA);
        assertInstanceOf(ContratFixe.class, alice.getContrat());
        assertEquals(LocalDate.of(2026, 3, 1), alice.getContrat().getDateDebut());

        MembreCommunaute atelier = membre(1);
        assertInstanceOf(ProsommateurProfessionnel.class, atelier);
        assertEquals("Atelier", session.getNom(atelier));
        assertEquals(-100, atelier.getSolde(), DELTA);
        assertInstanceOf(ContratVariable.class, atelier.getContrat());
        // La première date de fin était avant le début, elle a donc été redemandée.
        assertEquals(LocalDate.of(2026, 4, 1), atelier.getContrat().getDateFin());
    }

    @ParameterizedTest
    @EnumSource(TypeEquipement.class)
    void chaqueEquipementSeCreeAvecSesValeursParDefaut(TypeEquipement type) {
        // Les réponses vides gardent les valeurs par défaut, et le 1 final veut dire oui.
        ajouterEquipement(type, "", "", "", "", "", "", "", "", "", "", "1");

        Equipement equipement = membre(0).getEquipements().getFirst();
        assertEquals(type.libelle(), equipement.getNom());
        if (equipement instanceof Pilotable pilotable) {
            String etat = ActionPiloterAppareil.etat(pilotable);
            assertTrue(etat.startsWith("en marche") || etat.startsWith("branché"), etat);
        }
        session.avancerUneHeure();
    }

    @Test
    void laVoitureEstCreeeAvecLaChargeDemandee() {
        ajouterEquipement(TypeEquipement.VEHICULE_V2G, "Voiture", "50", "", "", "", "10", "33", "2");

        VehiculeElectriqueV2G voiture = membre(0).getEquipementsParType(VehiculeElectriqueV2G.class).getFirst();
        assertEquals(33, voiture.getEtatCharge(), DELTA);
        assertFalse(voiture.estActif());
    }

    @Test
    void laBatterieCommunautaireEstConfieeAuGestionnaire() {
        ConsoleDeTest.executer(new ActionAjouterBatterieCommunautaire(), session, "", "12", "", "", "");

        assertEquals(12, session.getGestionnaire().getBatteriesCommunautaires().getFirst().getCapacite(), DELTA);
        assertTrue(membre(0).getEquipements().isEmpty());
    }

    @Test
    void piloterProgrammeUnCycleEtSonHeureLimite() {
        ajouterEquipement(TypeEquipement.LAVE_LINGE, "", "", "", "2");
        session.avancerUneHeure();

        // Minuit est déjà passé, donc la question est posée une deuxième fois.
        ConsoleDeTest.executer(new ActionPiloterAppareil(), session,
                "1", "3", "", "0", "", "19", "", "23");

        LaveLinge laveLinge = membre(0).getEquipementsParType(LaveLinge.class).getFirst();
        assertEquals(LocalDateTime.of(2026, 3, 1, 19, 0), laveLinge.getInstantProgramme());
        assertEquals(LocalDateTime.of(2026, 3, 1, 23, 0), laveLinge.getHeureLimite());
    }

    @Test
    void piloterBrancheProgrammeEtDebrancheUneVoiture() {
        ajouterEquipement(TypeEquipement.VEHICULE_V2G, "", "", "", "", "", "", "", "2");
        VehiculeElectriqueV2G voiture = membre(0).getEquipementsParType(VehiculeElectriqueV2G.class).getFirst();

        ConsoleDeTest.executer(new ActionPiloterAppareil(), session, "1", "1");
        assertTrue(voiture.estActif());
        ConsoleDeTest.executer(new ActionPiloterAppareil(), session, "1", "3", "2026-03-02", "8");
        assertEquals(LocalDateTime.of(2026, 3, 2, 8, 0), voiture.getInstantProgramme());
        ConsoleDeTest.executer(new ActionPiloterAppareil(), session, "1", "2");
        assertFalse(voiture.estActif());
    }

    @Test
    void piloterSansAppareilEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> ConsoleDeTest.executer(new ActionPiloterAppareil(), session));
    }
}
