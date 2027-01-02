package simulation;

import java.io.Serializable;

/**
 * Données énergétiques d'un membre pour une heure. Les énergies sont en kWh, côté réseau.
 * <p>
 * Les flux des batteries et des véhicules vont dans {@code charge} et {@code decharge} : une
 * batterie rend ce qu'elle a pris, elle ne produit rien.
 *
 * @param production   énergie des sources du membre, positive ou nulle
 * @param consommation énergie des appareils du membre, positive ou nulle
 * @param charge       énergie prise par ses batteries et véhicules, positive ou nulle
 * @param decharge     énergie rendue par ses batteries et véhicules, positive ou nulle
 * @param bilanRestant énergie à vendre (positive) ou à acheter (négative) sur le marché, après
 *                     passage des batteries communautaires
 */
public record BilanMembre(
        double production,
        double consommation,
        double charge,
        double decharge,
        double bilanRestant) implements Serializable {

    /**
     * Vérifie les valeurs. La cohérence du bilan restant est contrôlée par {@link BilanHoraire},
     * qui seul connaît les flux communautaires.
     *
     * @throws IllegalArgumentException si une valeur n'est pas finie ou si une énergie est négative
     */
    public BilanMembre {
        verifierEnergieNonNegative(production, "production");
        verifierEnergieNonNegative(consommation, "consommation");
        verifierEnergieNonNegative(charge, "charge");
        verifierEnergieNonNegative(decharge, "décharge");
        if (!Double.isFinite(bilanRestant)) {
            throw new IllegalArgumentException("Le bilan restant doit être fini");
        }
    }

    /** Refuse une énergie négative, infinie ou non numérique. */
    private static void verifierEnergieNonNegative(double valeur, String nom) {
        if (!Double.isFinite(valeur) || valeur < 0) {
            throw new IllegalArgumentException("La " + nom + " doit être finie et positive ou nulle");
        }
    }
}
