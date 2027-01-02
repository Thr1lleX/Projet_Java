package marche;

import java.util.Comparator;
import java.util.List;

/**
 * Sert d'abord les membres les plus proches. Les pertes en ligne sont proportionnelles à la
 * distance, donc plus c'est court, moins on perd.
 * <p>
 * C'est un algorithme glouton : il prend la meilleure paire du moment sans regarder la suite. Il
 * est simple et rapide, mais rien ne garantit que le total des pertes soit le plus petit possible.
 */
public class AppariementParPertes implements StrategieAppariement {

    @Override
    public void trier(List<Paire> paires, List<Transaction> historique) {
        // À distance égale, sort garde l'ordre d'arrivée, donc l'ordre des prix.
        paires.sort(Comparator.comparingDouble(Paire::distance));
    }
}
