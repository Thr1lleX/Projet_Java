package console;

import marche.Transaction;
import simulation.ResultatMarcheHoraire;

import java.util.List;

/** Affiche toutes les transactions, même celles qui ont échoué. */
public final class ActionTransactions implements ActionMenu {

    @Override
    public String libelle() {
        return "Consulter les transactions";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        List<ResultatMarcheHoraire> resultats = session.getGestionnaire().getHistResultats();
        boolean aucune = true;
        for (int i = Questions.premiereHeure(saisie, resultats.size()); i < resultats.size(); i++) {
            for (Transaction transaction : resultats.get(i).getTransactions()) {
                aucune = false;
                saisie.afficher(Affichage.instant(transaction.getHorodatage()) + " : "
                        + decrire(session, transaction));
            }
        }
        if (aucune) {
            saisie.afficher("Aucune transaction.");
        }
    }

    /** Met une transaction sur une ligne. */
    static String decrire(Session session, Transaction transaction) {
        return session.getNom(transaction.getVendeur()) + " -> " + session.getNom(transaction.getAcheteur())
                + ", " + Affichage.energie(transaction.getQuantite())
                + " à " + Affichage.prix(transaction.getPrix())
                + " = " + Affichage.euros(transaction.getMontant())
                + " (" + Affichage.statut(transaction.getStatut()) + ")";
    }
}
