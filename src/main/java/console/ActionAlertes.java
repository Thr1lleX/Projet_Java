package console;

import membres.MembreCommunaute;
import reseau.AlerteReseau;
import simulation.ResultatMarcheHoraire;

import java.util.List;

/** Affiche les alertes heure par heure. */
public final class ActionAlertes implements ActionMenu {

    @Override
    public String libelle() {
        return "Consulter les alertes";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        List<ResultatMarcheHoraire> resultats = session.getGestionnaire().getHistResultats();
        boolean aucune = true;
        for (int i = Questions.premiereHeure(saisie, resultats.size()); i < resultats.size(); i++) {
            ResultatMarcheHoraire resultat = resultats.get(i);
            for (AlerteReseau alerte : resultat.getAlertes()) {
                aucune = false;
                saisie.afficher(Affichage.instant(resultat.getInstant()) + " : "
                        + Affichage.alerte(alerte.getType())
                        + ", " + Affichage.energie(alerte.getFluxConcerne()));
            }
            // Une alerte ne dit pas quel membre est concerné, il faut le chercher dans le résultat.
            String noms = "";
            for (MembreCommunaute membre : resultat.getMembresAvecContratExpire()) {
                if (!noms.isEmpty()) {
                    noms += ", ";
                }
                noms += session.getNom(membre);
            }
            if (!noms.isEmpty()) {
                saisie.afficher("  contrat non valide : " + noms);
            }
        }
        if (aucune) {
            saisie.afficher("Aucune alerte.");
        }
    }
}
