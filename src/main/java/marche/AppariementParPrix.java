package marche;

import java.util.List;

/** Règle de départ du marché : l'acheteur qui paie le plus, chez le vendeur le moins cher. */
public class AppariementParPrix implements StrategieAppariement {

    /** Ne fait rien, puisque les paires arrivent déjà classées par prix. */
    @Override
    public void trier(List<Paire> paires, List<Transaction> historique) {
    }
}
