package console;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class MenuPrincipalTest {

    private final ByteArrayOutputStream ecran = new ByteArrayOutputStream();
    private int executions;

    private Saisie saisie(String reponses) {
        return new Saisie(new Scanner(reponses), new PrintStream(ecran, true, StandardCharsets.UTF_8));
    }

    private String affichage() {
        return ecran.toString(StandardCharsets.UTF_8);
    }

    private static ActionMenu action(String libelle, Runnable effet) {
        return new ActionMenu() {
            @Override
            public String libelle() {
                return libelle;
            }

            @Override
            public void executer(Session session, Saisie saisie) {
                effet.run();
            }
        };
    }

    @Test
    void refuseUnParametreNul() {
        Session session = new Session();
        Saisie saisie = saisie("");
        assertThrows(IllegalArgumentException.class, () -> new MenuPrincipal(null, saisie, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new MenuPrincipal(session, null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new MenuPrincipal(session, saisie, null));
    }

    @Test
    void executeLactionChoisieJusquaZero() {
        new MenuPrincipal(new Session(), saisie("2\n2\n0\n2\n"), List.of(
                action("Première", () -> fail("Mauvaise action")),
                action("Seconde", () -> executions++))).lancer();

        assertEquals(2, executions);
        assertTrue(affichage().contains("Première"));
        assertTrue(affichage().contains("Seconde"));
    }

    @Test
    void redemandeUnChoixInconnu() {
        new MenuPrincipal(new Session(), saisie("9\nabc\n1\n0\n"),
                List.of(action("Seule", () -> executions++))).lancer();

        assertEquals(1, executions);
    }

    @Test
    void afficheLerreurDuneActionPuisContinue() {
        new MenuPrincipal(new Session(), saisie("1\n2\n0\n"), List.of(
                action("Refusée", () -> {
                    throw new IllegalArgumentException("Nom déjà pris");
                }),
                action("Suivante", () -> executions++))).lancer();

        assertTrue(affichage().contains("Nom déjà pris"));
        assertEquals(1, executions);
    }

    @Test
    void lesActionsParDefautRechargentLeScenario() {
        Session session = new Session();
        session.avancerUneHeure();
        List<ActionMenu> actions = MenuPrincipal.actionsParDefaut();
        int numero = 1 + actions.stream().map(ActionMenu::libelle).toList()
                .indexOf(new ActionChargerScenario().libelle());

        new MenuPrincipal(session, saisie(numero + "\n0\n"), actions).lancer();

        assertTrue(session.getGestionnaire().getHistBilans().isEmpty());
    }
}
