package console;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Échanges avec l'utilisateur : pose une question, lit la réponse et la redemande
 * tant qu'elle n'est pas valide. Seule classe de la console qui lit le clavier.
 * <p>
 * Toutes les lectures lèvent une {@link java.util.NoSuchElementException} si
 * l'entrée est terminée, au lieu de redemander sans fin.
 */
public final class Saisie {

    /** Source des réponses : le clavier, ou un texte préparé dans les tests. */
    private final Scanner entree;
    /** Destination des affichages. */
    private final PrintStream sortie;

    /**
     * Crée une saisie.
     *
     * @param entree source des réponses, lue ligne par ligne
     * @param sortie destination des questions et des messages
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public Saisie(Scanner entree, PrintStream sortie) {
        if (entree == null || sortie == null) {
            throw new IllegalArgumentException("Entrée et sortie obligatoires");
        }
        this.entree = entree;
        this.sortie = sortie;
    }

    /**
     * Affiche une ligne.
     *
     * @param ligne texte à afficher
     */
    public void afficher(String ligne) {
        sortie.println(ligne);
    }

    /**
     * Lit un texte non vide.
     *
     * @param question question affichée
     * @return la réponse, sans espaces au début ni à la fin
     */
    public String lireTexte(String question) {
        while (true) {
            afficher(question);
            String texte = entree.nextLine().trim();
            if (!texte.isEmpty()) {
                return texte;
            }
            afficher("Erreur : la saisie ne peut pas être vide.");
        }

    }

    /**
     * Lit un texte, avec une valeur par défaut si on appuie juste sur Entrée.
     *
     * @param question question affichée
     * @param defaut   valeur par défaut, affichée entre crochets
     * @return la réponse ou la valeur par défaut
     */
    public String lireTexte(String question, String defaut) {
        afficher(question + " [" + defaut + "]");
        String texte = entree.nextLine().trim();
        if (texte.isEmpty()) {
            return defaut;
        }
        return texte;
    }

    /**
     * Lit un entier compris entre deux bornes incluses.
     *
     * @param question question affichée
     * @param min      plus petite valeur acceptée
     * @param max      plus grande valeur acceptée
     * @return l'entier saisi
     * @throws IllegalArgumentException si {@code min > max}
     */
    public int lireEntier(String question, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("Bornes invalides : min > max");
        }
        while (true) {
            String texte = lireTexte(question);
            try {
                int entier = Integer.parseInt(texte);
                if (entier >= min && entier <= max) {
                    return entier;
                }
                afficher("Erreur : l'entier doit être compris entre " + min + " et " + max + ".");
            } catch (NumberFormatException e) {
                afficher("Erreur : veuillez saisir un entier valide.");
            }
        }
    }

    /**
     * Lit un nombre compris entre deux bornes incluses. La virgule et le point sont
     * acceptés ; une réponse vide donne la valeur par défaut.
     *
     * @param question question affichée, complétée par la valeur par défaut
     * @param min      plus petite valeur acceptée
     * @param max      plus grande valeur acceptée
     * @param defaut   valeur renvoyée si la réponse est vide
     * @return le nombre saisi, ou la valeur par défaut
     * @throws IllegalArgumentException si {@code min > max}
     */
    public double lireNombre(String question, double min, double max, double defaut) {
        if (min > max) {
            throw new IllegalArgumentException("Bornes invalides : min > max");
        }
        while (true) {
            afficher(question + " [" + defaut + "]");
            String texte = entree.nextLine().trim();
            if (texte.isEmpty()) {
                return defaut;
            }
            try {
                double nombre = Double.parseDouble(texte.replace(',', '.'));
                if (Double.isFinite(nombre) && nombre >= min && nombre <= max) {
                    return nombre;
                }
                afficher("Erreur : le nombre doit être compris entre " + min + " et " + max + ".");
            } catch (NumberFormatException e) {
                afficher("Erreur : veuillez saisir un nombre valide.");
            }
        }
    }

    /**
     * Lit une date au format AAAA-MM-JJ.
     *
     * @param question question affichée
     * @return la date saisie
     */
    public LocalDate lireDate(String question) {

        while (true) {
            String texte = lireTexte(question);

            try {
                return LocalDate.parse(texte);
            } catch (DateTimeParseException e) {
                afficher("Erreur : date attendue au format AAAA-MM-JJ.");
            }
        }

    }

    /**
     * Lit une date, avec une valeur par défaut si on appuie juste sur Entrée.
     *
     * @param question question affichée
     * @param defaut   valeur par défaut, affichée entre crochets
     * @return la date saisie, ou la valeur par défaut
     */
    public LocalDate lireDate(String question, LocalDate defaut) {
        while (true) {
            String texte = lireTexte(question, defaut.toString());
            try {
                return LocalDate.parse(texte);
            } catch (DateTimeParseException e) {
                afficher("Erreur : date attendue au format AAAA-MM-JJ.");
            }
        }
    }

    /**
     * Affiche des options numérotées à partir de 1 et lit le choix de
     * l'utilisateur.
     *
     * @param <T>      type des options
     * @param question question affichée
     * @param options  options proposées, au moins une
     * @param libelle  texte affiché pour chaque option
     * @return l'option choisie
     * @throws IllegalArgumentException s'il n'y a aucune option
     */
    public <T> T choisir(String question, List<T> options, Function<T, String> libelle) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("Au moins une option requise");
        }
        if (libelle == null) {
            throw new IllegalArgumentException("Libellé obligatoire");
        }
        afficher(question);
        for (int i = 0; i < options.size(); i++) {
            afficher((i + 1) + ". " + libelle.apply(options.get(i)));
        }
        int choix = lireEntier("Votre choix", 1, options.size());
        return options.get(choix - 1);
    }

}
