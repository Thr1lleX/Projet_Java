
package simulation;

import membres.MembreCommunaute;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bilan énergétique immuable transmis au marché pour un instant de simulation.
 */
public final class BilanHoraire {

    private final LocalDateTime instant;
    private final Map<MembreCommunaute, BilanMembre> bilansParMembre;
    private final double chargeCommunautaire;
    private final double dechargeCommunautaire;

    /** Constructeur historique, conservé pour compatibilité. */
    public BilanHoraire(LocalDateTime instant,
            Map<MembreCommunaute, BilanMembre> bilansParMembre) {
        this(instant, bilansParMembre, 0, 0);
    }

    /** Nouveau constructeur avec les charges et décharges communautaires (kWh). */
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

    public LocalDateTime getInstant() {
        return instant;
    }

    /** Map ordonnée suivant l'ordre fourni à la construction, non modifiable. */
    public Map<MembreCommunaute, BilanMembre> getBilansParMembre() {
        return bilansParMembre;
    }

    /** Énergie chargée par le système communautaire (kWh). */
    public double getChargeCommunautaire() {
        return chargeCommunautaire;
    }

    /** Énergie déchargée par le système communautaire (kWh). */
    public double getDechargeCommunautaire() {
        return dechargeCommunautaire;
    }
}
