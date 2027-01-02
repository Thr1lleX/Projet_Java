package console;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Enregistre la simulation en cours dans un fichier. */
public final class ActionSauvegarder implements ActionMenu {

    /** Dossier où écrire. */
    private final Path dossier;

    /** Crée l'action, avec le dossier de sauvegarde habituel. */
    public ActionSauvegarder() {
        this(FichiersSauvegarde.DOSSIER);
    }

    /** Pour les tests, qui écrivent dans un dossier temporaire. */
    ActionSauvegarder(Path dossier) {
        this.dossier = dossier;
    }

    @Override
    public String libelle() {
        return "Sauvegarder la simulation";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        String nom = saisie.lireTexte("Nom de la sauvegarde", "simulation");
        Path fichier = FichiersSauvegarde.fichier(dossier, nom);
        if (Files.exists(fichier)
                && !Questions.ouiNon(saisie, "Cette sauvegarde existe déjà, la remplacer ?")) {
            saisie.afficher("Sauvegarde abandonnée.");
            return;
        }
        try {
            session.sauvegarder(fichier);
        } catch (IOException e) {
            throw new IllegalArgumentException("Sauvegarde impossible (" + e.getMessage() + ")", e);
        }
        saisie.afficher("Simulation sauvegardée dans " + fichier + ".");
    }
}
