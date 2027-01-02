package console;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Remplace la simulation en cours par une simulation sauvegardée. */
public final class ActionReprendreSauvegarde implements ActionMenu {

    /** Dossier où chercher les sauvegardes. */
    private final Path dossier;

    /** Crée l'action, avec le dossier de sauvegarde habituel. */
    public ActionReprendreSauvegarde() {
        this(FichiersSauvegarde.DOSSIER);
    }

    /** Pour les tests, qui lisent dans un dossier temporaire. */
    ActionReprendreSauvegarde(Path dossier) {
        this.dossier = dossier;
    }

    @Override
    public String libelle() {
        return "Reprendre une simulation sauvegardée";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        try {
            List<String> noms = FichiersSauvegarde.noms(dossier);
            if (noms.isEmpty()) {
                saisie.afficher("Aucune sauvegarde pour l'instant.");
                return;
            }
            saisie.afficher("La simulation en cours sera remplacée.");
            int indice = Questions.choisirIndice(saisie, "Sauvegarde à reprendre :", noms);
            session.reprendre(dossier.resolve(noms.get(indice) + FichiersSauvegarde.EXTENSION));
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
        saisie.afficher("Simulation reprise à l'instant "
                + Affichage.instant(session.getGestionnaire().getInstantCourant()) + ".");
    }
}
