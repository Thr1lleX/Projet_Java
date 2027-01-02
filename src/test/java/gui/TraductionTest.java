package gui;

import console.ActionAvancer;
import console.ActionChoisirAppariement;
import console.ActionConsulterMembres;
import console.ActionHistoriqueMembre;
import console.ActionIndicateurs;
import console.ActionMenu;
import console.ActionPasserOffre;
import console.ActionPiloterAppareil;
import console.ActionPrevision;
import console.ActionTransactions;
import console.MenuPrincipal;
import console.Saisie;
import console.Session;
import org.junit.jupiter.api.Test;
import simulation.PasDeTemps;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class TraductionTest {

    /** Mots qui montrent qu'une phrase est restée en français. */
    private static final String FRANCAIS = "(?s).*\\b(le|la|les|du|des|une|heure|heures|pour|prix|solde|Erreur)\\b.*";

    private final Session session = new Session();

    /** Ce test échoue si on ajoute une action à la console sans la traduire. */
    @Test
    void chaqueActionDuMenuEstTraduite() {
        for (ActionMenu action : MenuPrincipal.actionsParDefaut()) {
            assertNotEquals(action.libelle(), Traduction.enAnglais(action.libelle()));
        }
    }

    @Test
    void lesPartiesVariablesSontReprises() {
        assertEquals("Added to Alice: Solar roof.", Traduction.enAnglais("Ajouté à Alice : Solar roof."));
        assertEquals("Error: the integer must be between 1 and 4.",
                Traduction.enAnglais("Erreur : l'entier doit être compris entre 1 et 4."));
        assertEquals("  A -> B, 0.66 kWh at 0.180 €/kWh = 0.12 € (rejected, grid full)",
                Traduction.enAnglais("  A -> B, 0,66 kWh à 0,180 €/kWh = 0,12 € (rejetée, réseau saturé)"));
    }

    @Test
    void laValeurParDefautEtLesNomsNeChangentPas() {
        assertEquals("Equipment name [Panneau solaire]",
                Traduction.enAnglais("Nom de l'équipement [Panneau solaire]"));
        assertEquals("2. Solar panel", Traduction.enAnglais("2. Panneau solaire"));
        assertEquals("1. Chez Léa", Traduction.enAnglais("1. Chez Léa"));
    }

    @Test
    void lesLignesVidesSontGardees() {
        assertEquals("No alert.\n\n", Traduction.enAnglais("Aucune alerte.\n\n"));
    }

    @Test
    void lesTextesDesActionsSontTraduitsEnEntier() {
        verifier(new ActionIndicateurs());
        verifier(new ActionPasserOffre(), "1", "1", "5", "0.1");
        verifier(new ActionConsulterMembres());
        verifier(new ActionAvancer(PasDeTemps.HEURE));
        verifier(new ActionAvancer(PasDeTemps.JOUR));
        verifier(new ActionPasserOffre(), "1", "2", "500", "");
        verifier(new ActionConsulterMembres());
        verifier(new ActionHistoriqueMembre(), "1", "1");
        verifier(new ActionTransactions(), "2");
        verifier(new ActionIndicateurs());
        verifier(new ActionChoisirAppariement(), "9", "3");
        verifier(new ActionPrevision(), "1");
        verifier(new ActionPiloterAppareil(), "1", "3", "2026-06-17", "8", "2026-06-17", "12");
    }

    private void verifier(ActionMenu action, String... reponses) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        action.executer(session, new Saisie(new Scanner(String.join("\n", reponses) + "\n"),
                new PrintStream(ecran, true, StandardCharsets.UTF_8)));
        for (String ligne : ecran.toString(StandardCharsets.UTF_8).lines().toList()) {
            String anglais = Traduction.enAnglais(ligne);
            // Les noms des équipements viennent de l'utilisateur, ils restent en français.
            assertFalse(anglais.replace("Batterie du quartier", "").matches(FRANCAIS), anglais);
        }
    }
}
