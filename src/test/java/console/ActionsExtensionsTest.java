package console;

import marche.AppariementParPertes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import simulation.PasDeTemps;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Tests des actions de sauvegarde, d'appariement et de prévision. */
class ActionsExtensionsTest {

    @TempDir
    Path dossier;

    private final Session session = new Session();

    private String sauvegarder(String... reponses) {
        return ConsoleDeTest.executer(new ActionSauvegarder(dossier), session, reponses);
    }

    private String reprendre(String... reponses) {
        return ConsoleDeTest.executer(new ActionReprendreSauvegarde(dossier), session, reponses);
    }

    @Test
    void onReprendLaSauvegardeChoisie() {
        sauvegarder("matin");
        session.avancerUneHeure();
        sauvegarder(""); // nom par défaut

        assertTrue(reprendre("1").contains("2026-06-15 00 h")); // "matin" avant "simulation"
        assertEquals(0, session.getGestionnaire().getHistBilans().size());
        reprendre("2");
        assertEquals(1, session.getGestionnaire().getHistBilans().size());
    }

    @Test
    void remplacerUneSauvegardeDemandeUneConfirmation() {
        sauvegarder("essai");
        session.avancerUneHeure();

        assertTrue(sauvegarder("essai", "2").contains("abandonnée"));
        reprendre("1");
        assertEquals(0, session.getGestionnaire().getHistBilans().size());

        session.avancerUneHeure();
        sauvegarder("essai", "1");
        reprendre("1");
        assertEquals(1, session.getGestionnaire().getHistBilans().size());
    }

    @Test
    void unNomQuiSortDuDossierEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> sauvegarder("../ailleurs"));
        assertTrue(sauvegarder("essai 2026_v-2").contains("sauvegardée"));
    }

    @Test
    void sansSauvegardeOnLeDitEtUneMauvaiseEstSignalee() throws Exception {
        assertTrue(reprendre().contains("Aucune sauvegarde"));

        Files.writeString(dossier.resolve("fausse.ser"), "n'importe quoi");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> reprendre("1"));
        assertTrue(e.getMessage().contains("illisible"));
    }

    @Test
    void uneEcritureImpossibleEstSignalee() throws Exception {
        // Un fichier porte le nom du dossier, donc on ne peut pas créer le dossier.
        Path fichier = Files.writeString(dossier.resolve("occupe"), "");
        assertThrows(IllegalArgumentException.class,
                () -> ConsoleDeTest.executer(new ActionSauvegarder(fichier), session, "essai"));
    }

    @Test
    void laRegleChoisieEstDonneeAuMarche() {
        String affichage = ConsoleDeTest.executer(new ActionChoisirAppariement(), session, "2");

        assertTrue(affichage.contains("0,00 kWh livrés"));
        assertInstanceOf(AppariementParPertes.class,
                session.getGestionnaire().getEtapeMarche().getMarche().getOptimiseur().getStrategie());
    }

    @Test
    void laPrevisionDemandeUnJourSimulePuisAfficheLeTableau() {
        ActionPrevision prevision = new ActionPrevision();
        assertThrows(IllegalArgumentException.class, () -> ConsoleDeTest.executer(prevision, session, "1"));

        ConsoleDeTest.executer(new ActionAvancer(PasDeTemps.JOUR), session);
        String communaute = ConsoleDeTest.executer(prevision, session, "1");
        assertTrue(communaute.contains("2026-06-16 00 h"));
        assertTrue(communaute.contains("2026-06-16 23 h"));
        assertTrue(communaute.contains("Plus gros manque attendu"));
        assertNotEquals(communaute, ConsoleDeTest.executer(prevision, session, "4"));
    }
}
