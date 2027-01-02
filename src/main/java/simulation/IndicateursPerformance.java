package simulation;

import exceptions.ContratInvalideException;
import marche.StatutTransaction;
import marche.Transaction;
import membres.MembreCommunaute;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Calcule les indicateurs économiques et énergétiques d'une simulation terminée ou en cours.
 * <p>
 * Le taux d'autoconsommation mesure la part de la consommation totale qui n'est pas restée
 * sous forme de déficit après le marché. Les économies individuelles comprennent, pour un
 * acheteur, la différence entre son tarif contractuel et le prix des transactions exécutées;
 * pour un vendeur, elles correspondent au revenu de vente de son surplus. Les transactions
 * non exécutées ne sont pas prises en compte.
 */
public final class IndicateursPerformance {

    /** Part de la consommation totale servie au sein de la communauté, dans [0, 1]. */
    private final double tauxAutoconsommationCollective;
    /** Économies et revenus de vente par membre, en euros. */
    private final Map<MembreCommunaute, Double> economiesParMembre;
    /** Somme des économies et revenus enregistrés pour les membres, en euros. */
    private final double economiesCommunaute;

    /**
     * Calcule un instantané des indicateurs à partir des historiques disponibles.
     *
     * @param gestionnaire simulation dont on veut mesurer les résultats
     * @throws IllegalArgumentException si le gestionnaire est nul
     * @throws IllegalStateException si le contrat d'un acheteur exécuté n'est plus valide
     *                               à l'instant de sa transaction
     */
    public IndicateursPerformance(GestionnaireCommunaute gestionnaire) {
        if (gestionnaire == null) {
            throw new IllegalArgumentException("Gestionnaire obligatoire");
        }

        double consommationTotale = 0.0;
        double deficitNonCouvertTotal = 0.0;
        for (BilanHoraire bilan : gestionnaire.getHistBilans()) {
            for (BilanMembre bilanMembre : bilan.getBilansParMembre().values()) {
                consommationTotale += bilanMembre.consommation();
            }
        }
        for (ResultatMarcheHoraire resultat : gestionnaire.getHistResultats()) {
            deficitNonCouvertTotal += resultat.getDeficitsNonCouverts().values().stream()
                    .mapToDouble(Double::doubleValue).sum();
        }
        tauxAutoconsommationCollective = partCouverte(consommationTotale, deficitNonCouvertTotal);

        Map<MembreCommunaute, Double> economies = new LinkedHashMap<>();
        for (MembreCommunaute membre : gestionnaire.getMembres()) {
            economies.put(membre, 0.0);
        }
        for (ResultatMarcheHoraire resultat : gestionnaire.getHistResultats()) {
            for (Transaction transaction : resultat.getTransactions()) {
                if (transaction.getStatut() != StatutTransaction.EXECUTEE) {
                    continue;
                }
                MembreCommunaute vendeur = transaction.getVendeur();
                MembreCommunaute acheteur = transaction.getAcheteur();
                double prixContrat;
                try {
                    prixContrat = acheteur.getContrat().calculerFacture(
                            1.0, transaction.getHorodatage());
                } catch (ContratInvalideException e) {
                    throw new IllegalStateException(
                            "Le contrat de l'acheteur n'est plus valide à l'instant de la transaction", e);
                }
                double economieAcheteur = transaction.getQuantite()
                        * (prixContrat - transaction.getPrix());
                economies.merge(acheteur, economieAcheteur, Double::sum);
                economies.merge(vendeur, transaction.getMontant(), Double::sum);
            }
        }
        economiesParMembre = Collections.unmodifiableMap(economies);
        economiesCommunaute = economies.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    /**
     * Calcule le même taux que {@link #getTauxAutoconsommationCollective()}, pour une seule heure.
     *
     * @param bilan    bilan énergétique de l'heure
     * @param resultat résultat du marché de la même heure
     * @return la part de la consommation couverte, dans [0, 1], ou rien si personne n'a consommé
     */
    public static OptionalDouble tauxAutoconsommation(BilanHoraire bilan, ResultatMarcheHoraire resultat) {
        double consommation = bilan.getBilansParMembre().values().stream()
                .mapToDouble(BilanMembre::consommation).sum();
        if (consommation == 0.0) {
            return OptionalDouble.empty();
        }
        double deficit = resultat.getDeficitsNonCouverts().values().stream()
                .mapToDouble(Double::doubleValue).sum();
        return OptionalDouble.of(partCouverte(consommation, deficit));
    }

    /** Part de la consommation qui n'est pas restée en déficit, 0 s'il n'y a pas de consommation. */
    private static double partCouverte(double consommation, double deficit) {
        return consommation == 0.0 ? 0.0
                : Math.max(0.0, Math.min(1.0, (consommation - deficit) / consommation));
    }

    /** {@return la part de la consommation servie par la communauté, dans [0, 1]} */
    public double getTauxAutoconsommationCollective() {
        return tauxAutoconsommationCollective;
    }

    /** {@return économies et revenus de vente par membre, en euros (non modifiable)} */
    public Map<MembreCommunaute, Double> getEconomiesParMembre() {
        return economiesParMembre;
    }

    /** {@return somme des économies et revenus de vente de la communauté, en euros} */
    public double getEconomiesCommunaute() {
        return economiesCommunaute;
    }
}
