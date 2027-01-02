package sauvegarde;

import membres.MembreCommunaute;
import simulation.GestionnaireCommunaute;
import simulation.ScenarioDemonstration;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tout ce qu'il faut pour reprendre une simulation là où on l'a laissée.
 * <p>
 * On regroupe tout dans un seul objet exprès. Java écrit alors chaque membre une seule fois, et
 * après la lecture le membre connu du gestionnaire, du scénario et de la table des noms est
 * toujours le même objet. Avec trois fichiers séparés, on aurait trois copies différentes.
 *
 * @param gestionnaire simulation : membres, équipements, réseau, marché et historiques
 * @param scenario     scénario de démonstration, ou {@code null} si la communauté a été créée à la main
 * @param noms         nom de chaque membre, dans l'ordre d'ajout
 */
public record EtatSimulation(
        GestionnaireCommunaute gestionnaire,
        ScenarioDemonstration scenario,
        Map<MembreCommunaute, String> noms) implements Serializable {

    /**
     * Vérifie que l'essentiel est là. Java repasse par ici quand il relit un fichier.
     *
     * @throws IllegalArgumentException si le gestionnaire ou les noms sont absents
     */
    public EtatSimulation {
        if (gestionnaire == null || noms == null) {
            throw new IllegalArgumentException("Gestionnaire et noms obligatoires");
        }
        noms = new LinkedHashMap<>(noms);
    }
}
