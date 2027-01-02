package console;

import marche.MarcheEnergie;
import marche.StatutTransaction;
import marche.Transaction;

/** Change l'ordre dans lequel le marché sert les membres. */
public final class ActionChoisirAppariement implements ActionMenu {

    @Override
    public String libelle() {
        return "Choisir qui le marché sert en premier";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        MarcheEnergie marche = session.getGestionnaire().getEtapeMarche().getMarche();

        // Pour pouvoir comparer les règles entre elles.
        double livree = 0;
        double perdue = 0;
        for (Transaction transaction : marche.getTransactions()) {
            if (transaction.getStatut() == StatutTransaction.EXECUTEE) {
                livree += transaction.getQuantite();
                perdue += transaction.getQuantiteInjectee() - transaction.getQuantite();
            }
        }
        saisie.afficher("Échanges depuis le début : " + Affichage.energie(livree) + " livrés, "
                + Affichage.energie(perdue) + " perdus en ligne.");

        TypeAppariement type = TypeAppariement.demander(saisie);
        marche.getOptimiseur().changerStrategie(type.creer());
        saisie.afficher("Règle appliquée à partir de la prochaine heure.");
    }
}
