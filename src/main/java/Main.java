import console.MenuPrincipal;
import console.Saisie;
import console.Session;

import java.util.Scanner;

/** Point d'entrée de l'application AGORA-ÉNERGIE : lance l'interface console. */
public final class Main {

    /** Classe non instanciable. */
    private Main() {
    }

    /**
     * Lance l'application.
     *
     * @param args arguments de la ligne de commande (non utilisés)
     */
    public static void main(String[] args) {
        System.out.println("AGORA-ÉNERGIE — simulateur de communauté énergétique locale");
        // Encodage du clavier : sans lui, les accents saisis sous Windows seraient mal lus.
        Scanner clavier = new Scanner(System.in, System.getProperty("stdin.encoding", "UTF-8"));
        new MenuPrincipal(new Session(), new Saisie(clavier, System.out),
                MenuPrincipal.actionsParDefaut()).lancer();
    }
}
