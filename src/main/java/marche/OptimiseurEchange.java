package marche;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Propose au marché l'ordre dans lequel essayer les échanges. Le choix de l'ordre est laissé à
 * une {@link StrategieAppariement}, qu'on peut changer en cours de simulation.
 * <p>
 * L'optimiseur ne fait que proposer. C'est {@link MarcheEnergie} qui vérifie les prix, les
 * contrats et la place dans le réseau, puis qui fait les échanges.
 */
public class OptimiseurEchange implements Serializable {

    /** Règle utilisée pour ranger les paires. */
    private StrategieAppariement strategie;

    /**
     * Crée un optimiseur.
     *
     * @param strategie règle de départ
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public OptimiseurEchange(StrategieAppariement strategie) {
        changerStrategie(strategie);
    }

    /**
     * Change la règle, à partir de la prochaine heure simulée.
     *
     * @param strategie nouvelle règle
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public void changerStrategie(StrategieAppariement strategie) {
        if (strategie == null) {
            throw new IllegalArgumentException("Stratégie d'appariement obligatoire");
        }
        this.strategie = strategie;
    }

    /** {@return la règle utilisée en ce moment} */
    public StrategieAppariement getStrategie() {
        return strategie;
    }

    /**
     * Forme toutes les paires vendeur / acheteur et les range.
     *
     * @param ventes     offres de vente, de la moins chère à la plus chère
     * @param achats     demandes d'achat, de celle qui paie le plus à celle qui paie le moins
     * @param historique transactions du marché depuis le début
     * @return les paires, la première à servir en tête
     */
    public List<Paire> proposer(List<Offre> ventes, List<Offre> achats, List<Transaction> historique) {
        List<Paire> paires = new ArrayList<>();
        for (Offre achat : achats) {
            for (Offre vente : ventes) {
                paires.add(new Paire(vente, achat));
            }
        }
        strategie.trier(paires, historique);
        return paires;
    }
}
