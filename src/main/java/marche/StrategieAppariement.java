package marche;

import java.io.Serializable;
import java.util.List;

/**
 * Patron Stratégie : décide quelles paires vendeur / acheteur passent en premier. C'est
 * important quand il n'y a pas assez d'énergie, ou pas assez de place dans le réseau, pour
 * tout le monde.
 */
public interface StrategieAppariement extends Serializable {

    /**
     * Range les paires, la première à servir en tête.
     *
     * @param paires     paires à ranger, modifiées sur place. Elles arrivent classées par prix :
     *                   l'acheteur qui paie le plus d'abord, puis le vendeur le moins cher
     * @param historique toutes les transactions du marché depuis le début
     */
    void trier(List<Paire> paires, List<Transaction> historique);
}
