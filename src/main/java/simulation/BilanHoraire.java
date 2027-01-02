
package simulation;

import membres.MembreCommunaute;
import reseau.ZoneReseau;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bilan énergétique immuable transmis au marché pour un instant de simulation.
 */
public final class BilanHoraire implements Serializable {

    /** Début de l'heure décrite. */
    private final LocalDateTime instant;
    /** Bilan de chaque membre, dans l'ordre fourni à la construction. */
    private final Map<MembreCommunaute, BilanMembre> bilansParMembre;
    /** Énergie prise par les batteries communautaires, en kWh. */
    private final double chargeCommunautaire;
    /** Énergie rendue par les batteries communautaires, en kWh. */
    private final double dechargeCommunautaire;

    /**
     * Crée un bilan sans flux de batterie communautaire.
     *
     * @param instant         début de l'heure décrite
     * @param bilansParMembre bilan de chaque membre
     * @throws IllegalArgumentException dans les mêmes cas que le constructeur complet
     */
    public BilanHoraire(LocalDateTime instant,
            Map<MembreCommunaute, BilanMembre> bilansParMembre) {
        this(instant, bilansParMembre, 0, 0);
    }

    /**
     * Crée un bilan et vérifie sa cohérence : sur l'ensemble des membres, la somme des bilans
     * restants vaut production − consommation − charge + décharge, moins la charge et plus la
     * décharge communautaires, à {@link ZoneReseau#TOLERANCE_KWH} près.
     *
     * @param instant               début de l'heure décrite
     * @param bilansParMembre       bilan de chaque membre
     * @param chargeCommunautaire   énergie prise par les batteries communautaires (kWh, positive ou nulle)
     * @param dechargeCommunautaire énergie rendue par les batteries communautaires (kWh, positive ou nulle)
     * @throws IllegalArgumentException si un paramètre est absent, hors limites, ou si les bilans
     *                                  restants sont incohérents avec les flux
     */
    public BilanHoraire(LocalDateTime instant,
            Map<MembreCommunaute, BilanMembre> bilansParMembre,
            double chargeCommunautaire,
            double dechargeCommunautaire) {

        if (instant == null) {
            throw new IllegalArgumentException("Instant obligatoire");
        }
        if (bilansParMembre == null) {
            throw new IllegalArgumentException("Bilans des membres obligatoires");
        }
        if (!Double.isFinite(chargeCommunautaire) || chargeCommunautaire < 0) {
            throw new IllegalArgumentException("Charge communautaire invalide");
        }
        if (!Double.isFinite(dechargeCommunautaire) || dechargeCommunautaire < 0) {
            throw new IllegalArgumentException("Décharge communautaire invalide");
        }

        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilansParMembre.entrySet()) {
            if (entree.getKey() == null || entree.getValue() == null) {
                throw new IllegalArgumentException(
                        "Chaque membre doit avoir un bilan non nul");
            }
        }
        double bilanTotal = 0.0;
        double sommeRestants = 0.0;

        for (BilanMembre bilan : bilansParMembre.values()) {
            bilanTotal += bilan.production()
                    - bilan.consommation()
                    - bilan.charge()
                    + bilan.decharge();
            sommeRestants += bilan.bilanRestant();
        }

        bilanTotal -= chargeCommunautaire;
        bilanTotal += dechargeCommunautaire;

        if (Math.abs(bilanTotal - sommeRestants) > ZoneReseau.TOLERANCE_KWH) {
            throw new IllegalArgumentException(
                    "Bilans restants incohérents avec les flux de l'heure : "
                            + sommeRestants + " kWh au lieu de " + bilanTotal + " kWh");
        }
        this.instant = instant;
        this.bilansParMembre = Collections.unmodifiableMap(
                new LinkedHashMap<>(bilansParMembre));
        this.chargeCommunautaire = chargeCommunautaire;
        this.dechargeCommunautaire = dechargeCommunautaire;
    }

    /** {@return le début de l'heure décrite} */
    public LocalDateTime getInstant() {
        return instant;
    }

    /** {@return le bilan de chaque membre, dans l'ordre fourni à la construction (non modifiable)} */
    public Map<MembreCommunaute, BilanMembre> getBilansParMembre() {
        return bilansParMembre;
    }

    /** {@return l'énergie prise par les batteries communautaires, en kWh} */
    public double getChargeCommunautaire() {
        return chargeCommunautaire;
    }

    /** {@return l'énergie rendue par les batteries communautaires, en kWh} */
    public double getDechargeCommunautaire() {
        return dechargeCommunautaire;
    }
}
