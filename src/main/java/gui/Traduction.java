package gui;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Traduit en anglais les textes de la console et du noyau, pour l'interface graphique.
 * <p>
 * Les phrases sont dans le fichier {@code anglais.txt}, une par ligne : {@code français => anglais}.
 * Les parties qui changent (un nom, une quantité) y sont notées {@code {1}}, {@code {2}}, etc. Pour
 * ajouter une action à la console, il suffit donc d'ajouter ses phrases dans ce fichier.
 * <p>
 * Un texte inconnu est laissé tel quel : c'est le cas des noms donnés par l'utilisateur.
 */
final class Traduction {

    private static final String FICHIER = "anglais.txt";
    private static final String SEPARATEUR = " => ";

    /** Choix numéroté : seul le texte après le numéro est à traduire. */
    private static final Pattern OPTION = Pattern.compile("(\\d+\\. )(.+)");
    /** Question suivie de sa valeur par défaut, qu'il ne faut pas traduire. */
    private static final Pattern QUESTION = Pattern.compile("(.+?)( \\[.*])");
    /** Partie variable d'une phrase du fichier. */
    private static final Pattern TROU = Pattern.compile("\\{\\d}");

    /** Phrases fixes. */
    private static final Map<String, String> PHRASES = new HashMap<>();
    /** Phrases avec des parties variables, essayées dans l'ordre du fichier. */
    private static final Map<Pattern, String> MODELES = new LinkedHashMap<>();

    static {
        for (String ligne : lireFichier()) {
            if (ligne.isBlank() || ligne.startsWith("#")) {
                continue;
            }
            int milieu = ligne.indexOf(SEPARATEUR);
            String francais = ligne.substring(0, milieu);
            String anglais = ligne.substring(milieu + SEPARATEUR.length());
            if (TROU.matcher(francais).find()) {
                MODELES.put(modele(francais), anglais);
            } else {
                PHRASES.put(francais, anglais);
            }
        }
    }

    private Traduction() {
    }

    /**
     * Traduit un texte ligne par ligne.
     *
     * @param texte texte en français, sur une ou plusieurs lignes
     * @return le texte en anglais, où les lignes inconnues sont restées en français
     */
    static String enAnglais(String texte) {
        return Arrays.stream(texte.split("\n", -1)) // -1 pour garder les lignes vides de la fin
                .map(Traduction::traduireLigne)
                // Les nombres de la console sont écrits avec une virgule.
                .map(ligne -> ligne.replaceAll("(?<=\\d),(?=\\d)", "."))
                .collect(Collectors.joining("\n"));
    }

    private static String traduireLigne(String ligne) {
        String texte = ligne.strip();
        String retrait = ligne.substring(0, ligne.indexOf(texte));

        // Les colonnes d'un tableau sont séparées par plusieurs espaces.
        String exacte = PHRASES.get(texte.replaceAll(" +", " "));
        if (exacte != null) {
            return retrait + exacte;
        }
        Matcher option = OPTION.matcher(texte);
        if (option.matches()) {
            return retrait + option.group(1) + traduireLigne(option.group(2));
        }
        Matcher question = QUESTION.matcher(texte);
        if (question.matches()) {
            return retrait + traduireLigne(question.group(1)) + question.group(2);
        }
        for (Map.Entry<Pattern, String> modele : MODELES.entrySet()) {
            Matcher m = modele.getKey().matcher(texte);
            if (m.matches()) {
                return retrait + remplir(modele.getValue(), m);
            }
        }
        return ligne;
    }

    /** Remet les parties variables à leur place. Elles peuvent elles-mêmes être à traduire. */
    private static String remplir(String anglais, Matcher valeurs) {
        return TROU.matcher(anglais).replaceAll(trou -> {
            int numero = Character.getNumericValue(trou.group().charAt(1));
            return Matcher.quoteReplacement(traduireLigne(valeurs.group(numero)));
        });
    }

    /** Transforme une phrase du fichier en expression régulière : chaque trou accepte n'importe quoi. */
    private static Pattern modele(String francais) {
        return Pattern.compile(TROU.matcher(Pattern.quote(francais)).replaceAll("\\\\E(.+?)\\\\Q"));
    }

    private static List<String> lireFichier() {
        try (InputStream flux = Traduction.class.getResourceAsStream(FICHIER)) {
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Fichier de traduction illisible", e);
        }
    }
}
