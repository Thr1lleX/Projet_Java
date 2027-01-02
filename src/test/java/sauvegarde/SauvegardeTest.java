package sauvegarde;

import commun.JeuDeTest;
import console.Session;
import contrats.ContratVariable;
import equipements.Batterie;
import equipements.ChauffeEau;
import equipements.Cogeneration;
import equipements.Eolienne;
import equipements.Equipement;
import equipements.Hydrolienne;
import equipements.LaveLinge;
import equipements.PanneauSolaire;
import equipements.PompeAChaleur;
import equipements.VehiculeElectriqueV2G;
import marche.AppariementParEquite;
import marche.MarcheEnergie;
import marche.Offre;
import marche.TarificationDynamique;
import marche.Transaction;
import marche.TypeOffre;
import membres.MembreCommunaute;
import membres.ProsommateurProfessionnel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;
import simulation.EtapeMarche;
import simulation.GestionnaireCommunaute;
import simulation.PasDeTemps;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SauvegardeTest {

    @TempDir
    Path dossier;

    private final Session session = new Session();

    private static void avancer(Session session, int heures) {
        for (int i = 0; i < heures; i++) {
            session.avancerUneHeure();
        }
    }

    /** Enregistre la session et la relit dans une nouvelle. */
    private Session copie(Session originale) throws IOException {
        Path fichier = dossier.resolve("copie.ser");
        originale.sauvegarder(fichier);
        Session reprise = new Session();
        reprise.reprendre(fichier);
        return reprise;
    }

    /** Compare tout l'historique et l'état courant, sans aucune tolérance. */
    private static void assertMemeEtat(Session attendue, Session obtenue) {
        GestionnaireCommunaute a = attendue.getGestionnaire();
        GestionnaireCommunaute b = obtenue.getGestionnaire();
        assertEquals(a.getInstantCourant(), b.getInstantCourant());
        assertEquals(a.getMembres(), b.getMembres());
        for (int i = 0; i < a.getMembres().size(); i++) {
            MembreCommunaute ma = a.getMembres().get(i);
            MembreCommunaute mb = b.getMembres().get(i);
            assertEquals(attendue.getNom(ma), obtenue.getNom(mb));
            assertEquals(ma.getSolde(), mb.getSolde());
            assertEquals(ma.getHistConso(), mb.getHistConso());
            assertEquals(ma.getHistProd(), mb.getHistProd());
            assertEquals(ma.getContrat().getId(), mb.getContrat().getId());
            assertEquals(ma.getOffresActives().toString(), mb.getOffresActives().toString());
            assertEquals(pannes(ma), pannes(mb));
        }
        assertEquals(a.getHistBilans().size(), b.getHistBilans().size());
        for (int i = 0; i < a.getHistBilans().size(); i++) {
            assertEquals(a.getHistBilans().get(i).getBilansParMembre(), b.getHistBilans().get(i).getBilansParMembre());
            assertEquals(List.copyOf(a.getHistCharges().get(i).values()),
                    List.copyOf(b.getHistCharges().get(i).values()));
            assertEquals(a.getHistResultats().get(i).getDeficitsNonCouverts(),
                    b.getHistResultats().get(i).getDeficitsNonCouverts());
            assertEquals(a.getHistResultats().get(i).getTransactions().stream().map(SauvegardeTest::texte).toList(),
                    b.getHistResultats().get(i).getTransactions().stream().map(SauvegardeTest::texte).toList());
        }
        assertEquals(a.getZoneReseau().getAlertes().size(), b.getZoneReseau().getAlertes().size());
    }

    private static List<Boolean> pannes(MembreCommunaute membre) {
        return membre.getEquipements().stream().map(Equipement::estEnPanne).toList();
    }

    private static String texte(Transaction t) {
        return t.getHorodatage() + " " + t.getVendeur().getId() + " " + t.getAcheteur().getId() + " "
                + t.getQuantite() + " " + t.getPrix() + " " + t.getStatut();
    }

    /** 0 : rien de simulé ; 10 : voiture partie ; 18 : juste avant son retour ; 30 : deuxième jour. */
    @ParameterizedTest
    @ValueSource(ints = {0, 10, 18, 30})
    void leScenarioReprisDonneLesMemesResultatsQueSansSauvegarde(int heuresAvant) throws IOException {
        avancer(session, heuresAvant);
        Session reprise = copie(session);
        assertMemeEtat(session, reprise);

        avancer(session, 48);
        avancer(reprise, 48);
        assertMemeEtat(session, reprise);
    }

    @Test
    void leMembreReluEstLeMemePartout() throws IOException {
        avancer(session, 12);
        GestionnaireCommunaute relu = copie(session).getGestionnaire();

        MembreCommunaute membre = relu.getMembres().getFirst();
        MembreCommunaute dansLeBilan = relu.getHistBilans().getFirst().getBilansParMembre().keySet().iterator().next();
        assertSame(membre, dansLeBilan);
        assertSame(relu.getZoneReseau(), membre.getEquipements().getFirst().getZone());
    }

    /** Tous les équipements, une panne, une offre en attente, et les règles de prix et d'échange non standard. */
    @Test
    void uneCommunauteCreeeALaMainEstRepriseEnEntier() throws Exception {
        ZoneReseau zone = new ZoneReseau(50, 0.02, new ConditionsEnvironnementales(600, 9, 5));
        MarcheEnergie marche = new MarcheEnergie(new TarificationDynamique(0.2));
        marche.getOptimiseur().changerStrategie(new AppariementParEquite());
        // Météo fixe : elle est décrite par une lambda, qui doit passer aussi.
        session.demarrer(new GestionnaireCommunaute(zone, new EtapeMarche(marche), PasDeTemps.HEURE, JeuDeTest.MIDI));

        MembreCommunaute alice = JeuDeTest.membre(20);
        Cogeneration cogeneration = new Cogeneration("Cogénération", zone, 5);
        cogeneration.activer();
        LaveLinge laveLinge = new LaveLinge("Lave-linge", zone, 2, 1);
        laveLinge.programmerCycle(JeuDeTest.MIDI.plusHours(5), JeuDeTest.MIDI.plusHours(14));
        for (Equipement e : List.of(new PanneauSolaire("Panneaux", zone, 9, 45, 0.2),
                new Eolienne("Éolienne", zone, 2, 3, 12, 25), new Hydrolienne("Hydrolienne", zone, 2),
                cogeneration, new Batterie("Batterie", zone, 10, 0.0001, 3, 0.95), laveLinge)) {
            alice.ajouterEquipement(e);
        }
        MembreCommunaute bob = new ProsommateurProfessionnel(new Position(1, 2), new ContratVariable(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.5), 100, 10);
        ChauffeEau chauffeEau = new ChauffeEau("Chauffe-eau", zone, 3, 200, 55, 15, 20, 0.01, 20);
        chauffeEau.activer();
        PompeAChaleur pompe = new PompeAChaleur("Pompe à chaleur", zone, 3, 3.5, 0.1, 20, 7, 0.4);
        pompe.activer();
        VehiculeElectriqueV2G voiture = new VehiculeElectriqueV2G("Voiture", zone, 40, 0.0001, 7, 0.9, 15);
        voiture.activer();
        voiture.reprogrammer(JeuDeTest.MIDI.plusHours(20));
        for (Equipement e : List.of(chauffeEau, pompe, voiture)) {
            bob.ajouterEquipement(e);
        }
        session.ajouterMembre("Alice", alice);
        session.ajouterMembre("Bob", bob);
        avancer(session, 6);
        alice.getEquipements().getFirst().setEnPanne(true);
        alice.proposerOffre(new Offre(alice, TypeOffre.VENTE, 0.5, 0.1));

        Session reprise = copie(session);
        assertMemeEtat(session, reprise);
        assertEquals(1, reprise.getGestionnaire().getMembres().getFirst().getOffresActives().size());
        assertInstanceOf(AppariementParEquite.class,
                reprise.getGestionnaire().getEtapeMarche().getMarche().getOptimiseur().getStrategie());

        avancer(session, 30);
        avancer(reprise, 30);
        assertMemeEtat(session, reprise);
    }

    @Test
    void unFichierAbsentOuAbimeNeTouchePasALaSimulation() throws IOException {
        avancer(session, 3);
        GestionnaireCommunaute avant = session.getGestionnaire();
        Path bon = dossier.resolve("bon.ser");
        session.sauvegarder(bon);

        byte[] octets = Files.readAllBytes(bon);
        Path coupe = Files.write(dossier.resolve("coupe.ser"), Arrays.copyOf(octets, octets.length / 2));
        Path texte = Files.writeString(dossier.resolve("texte.ser"), "pas une sauvegarde");
        Path vide = Files.write(dossier.resolve("vide.ser"), new byte[0]);

        for (Path fichier : List.of(dossier.resolve("absent.ser"), coupe, texte, vide)) {
            assertThrows(IOException.class, () -> session.reprendre(fichier), fichier.toString());
            assertSame(avant, session.getGestionnaire());
        }
    }

    @Test
    void lesInformationsObligatoiresSontVerifiees() {
        assertThrows(IllegalArgumentException.class, () -> new EtatSimulation(null, null, java.util.Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new EtatSimulation(session.getGestionnaire(), null, null));
    }
}
