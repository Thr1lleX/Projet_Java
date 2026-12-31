package console;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** Joue le rôle de l'utilisateur en donnant à la console des réponses écrites d'avance. */
final class ConsoleDeTest {

    private ConsoleDeTest() {
    }

    /**
     * @param reponses une réponse par question, vide pour garder la valeur par défaut
     * @return tout ce que l'action a affiché
     */
    static String executer(ActionMenu action, Session session, String... reponses) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        action.executer(session, saisie(ecran, reponses));
        return ecran.toString(StandardCharsets.UTF_8);
    }

    /** @return saisie qui lit les réponses et écrit sur l'écran donné */
    static Saisie saisie(ByteArrayOutputStream ecran, String... reponses) {
        return new Saisie(new Scanner(String.join("\n", reponses) + "\n"),
                new PrintStream(ecran, true, StandardCharsets.UTF_8));
    }
}
