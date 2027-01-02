package console;

import membres.MembreCommunaute;
import simulation.GestionnaireCommunaute;
import simulation.ScenarioDemonstration;
import simulation.PasDeTemps;
import sauvegarde.EtatSimulation;
import sauvegarde.Sauvegarde;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simulation en cours dans la console, et nom de chaque membre. Le noyau métier
 * n'identifie un membre que par un UUID, impossible à saisir.
 * <p>
 * Une session contient toujours une simulation : le scénario de démonstration
 * au départ.
 */
public final class Session {

    /** Gestionnaire de la simulation en cours. */
    private GestionnaireCommunaute gestionnaire;
    /**
     * Scénario en cours, ou {@code null} si la communauté a été créée à la main. On en a
     * besoin pour avancer : c'est lui qui rebranche la voiture le soir.
     */
    private ScenarioDemonstration scenario;
    /** Nom de chaque membre, dans l'ordre d'ajout. */
    private final Map<MembreCommunaute, String> noms = new LinkedHashMap<>();

    /** Crée une session sur le scénario de démonstration. */
    public Session() {
        chargerScenario();
    }

    /** Remplace la simulation en cours par un scénario de démonstration neuf. */
    public void chargerScenario() {
        this.scenario = new ScenarioDemonstration();
        this.gestionnaire = scenario.getGestionnaire();
        // gestion des noms
        noms.clear();
        noms.put(scenario.getMaisonSolaire(), "Maison solaire");
        noms.put(scenario.getFamille(), "Famille");
        noms.put(scenario.getAtelier(), "Atelier");
    }

    /**
     * Remplace la simulation en cours par une communauté sans membre.
     *
     * @param nouveau gestionnaire sans membre, au pas d'une heure
     * @throws IllegalArgumentException si le gestionnaire est nul, contient déjà
     *                                  des membres ou n'avance pas d'une heure
     *                                  à la fois
     */
    public void demarrer(GestionnaireCommunaute nouveau) {
        if (nouveau == null) {
            throw new IllegalArgumentException("Gestionnaire obligatoire");
        }
        if (!nouveau.getMembres().isEmpty()) {
            throw new IllegalArgumentException("Le gestionnaire ne doit contenir aucun membre");
        }
        if (nouveau.getPas() != PasDeTemps.HEURE) {
            throw new IllegalArgumentException("Le pas de temps doit être d'une heure");
        }

        this.gestionnaire = nouveau;
        this.scenario = null;
        noms.clear();
    }

    /**
     * Ajoute un membre à la simulation en cours.
     *
     * @param nom    nom du membre, non vide et pas encore utilisé
     * @param membre membre à ajouter
     * @throws IllegalArgumentException si le nom est vide ou déjà pris, ou si le
     *                                  gestionnaire refuse le membre ; rien n'est
     *                                  alors ajouté
     */
    public void ajouterMembre(String nom, MembreCommunaute membre) {

        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Nom de membre obligatoire");
        }
        String nomNettoye = nom.trim();
        if (noms.containsValue(nomNettoye)) {
            throw new IllegalArgumentException("Nom déjà utilisé : " + nomNettoye);
        }

        gestionnaire.ajouterMembre(membre);
        noms.put(membre, nomNettoye);

    }

    /** Fait avancer la simulation en cours d'une heure. */
    public void avancerUneHeure() {
        if (scenario == null) {
            gestionnaire.simuler();
        } else {
            scenario.simulerHeure();
        }
    }

    /**
     * Enregistre la simulation en cours dans un fichier, sans la modifier.
     *
     * @param fichier fichier à écrire, remplacé s'il existe déjà
     * @throws IOException si l'écriture échoue
     */
    public void sauvegarder(Path fichier) throws IOException {
        Sauvegarde.ecrire(new EtatSimulation(gestionnaire, scenario, noms), fichier);
    }

    /**
     * Remplace la simulation en cours par celle d'un fichier. Si la lecture échoue, la
     * simulation en cours n'est pas touchée.
     *
     * @param fichier fichier écrit par {@link #sauvegarder}
     * @throws IOException si le fichier est absent ou illisible
     */
    public void reprendre(Path fichier) throws IOException {
        EtatSimulation etat = Sauvegarde.lire(fichier);
        this.gestionnaire = etat.gestionnaire();
        this.scenario = etat.scenario();
        noms.clear();
        noms.putAll(etat.noms());
    }

    /**
     * Donne le nom d'un membre.
     *
     * @param membre membre de la simulation en cours
     * @return son nom
     * @throws IllegalArgumentException si le membre n'est pas dans la simulation en
     *                                  cours
     */
    public String getNom(MembreCommunaute membre) {
        String nom = noms.get(membre);
        if (nom == null) {
            throw new IllegalArgumentException("Membre absent de la simulation en cours");
        }
        return nom;
    }

    /** {@return le gestionnaire de la simulation en cours} */
    public GestionnaireCommunaute getGestionnaire() {
        return gestionnaire;
    }
}
