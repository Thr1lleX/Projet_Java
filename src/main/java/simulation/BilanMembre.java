package simulation;

/** Données énergétiques d'un membre pour un pas horaire. Les énergies sont en kWh. */
public record BilanMembre(
        double production,
        double consommation,
        double charge,
        double decharge,
        double bilanRestant) {

    public BilanMembre {
        verifierEnergieNonNegative(production, "production");
        verifierEnergieNonNegative(consommation, "consommation");
        verifierEnergieNonNegative(charge, "charge");
        verifierEnergieNonNegative(decharge, "décharge");
        if (!Double.isFinite(bilanRestant)) {
            throw new IllegalArgumentException("Le bilan restant doit être fini");
        }
    }

    private static void verifierEnergieNonNegative(double valeur, String nom) {
        if (!Double.isFinite(valeur) || valeur < 0) {
            throw new IllegalArgumentException("La " + nom + " doit être finie et positive ou nulle");
        }
    }
}
