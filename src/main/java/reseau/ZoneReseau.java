package reseau;

import exceptions.DepassementCapaciteReseauException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Zone du réseau : capacité de transit, pertes, conditions environnementales, alertes. */
public class ZoneReseau {

    /**
     * Quantité d'énergie négligeable (kWh). Elle absorbe les arrondis des calculs en
     * {@code double} : 1 - 0,9 donne un peu moins de 0,1 et créerait une fausse surcharge.
     */
    public static final double TOLERANCE_KWH = 1e-9;

    private final double capaciteMaxTransit; // kWh par pas de temps
    private final double coefPertes;         // pertes par km, dans [0 ; 1]
    private final ConditionsEnvironnementales conditions;
    private final List<AlerteReseau> alertes = new ArrayList<>();
    private LocalDateTime instantFlux;       // pas de temps auquel se rapporte fluxCumule
    private double fluxCumule;               // kWh déjà transités pendant ce pas

    public ZoneReseau(double capaciteMaxTransit, double coefPertes,
                      ConditionsEnvironnementales conditions) {
        if (capaciteMaxTransit <= 0) throw new IllegalArgumentException("Capacité > 0 requise");
        if (coefPertes < 0 || coefPertes > 1) throw new IllegalArgumentException("Coef. de pertes dans [0 ; 1]");
        if (conditions == null) throw new IllegalArgumentException("Conditions obligatoires");
        this.capaciteMaxTransit = capaciteMaxTransit;
        this.coefPertes = coefPertes;
        this.conditions = conditions;
    }

    public double getCapaciteMaxTransit() { return capaciteMaxTransit; }
    public double getCoefPertes() { return coefPertes; }
    public List<AlerteReseau> getAlertes() { return Collections.unmodifiableList(alertes); }

    /** @return conditions environnementales de la zone (ensoleillement, vent, température) */
    public ConditionsEnvironnementales getFacteursEnvironnementaux() { return conditions; }

    /** @return fraction d'énergie perdue, proportionnelle à la distance (km) et bornée à 1 */
    public double calculerPertes(double distance) {
        if (distance < 0) throw new IllegalArgumentException("Distance négative interdite");
        return Math.min(1.0, coefPertes * distance);
    }

    /**
     * Capacité encore libre pendant un pas de temps. Tous les flux enregistrés au même
     * instant partagent la capacité de la zone ; un nouvel instant la rétablit entièrement.
     *
     * @param instant instant simulé, qui identifie le pas de temps
     * @return capacité restante (kWh, >= 0)
     */
    public double capaciteRestante(LocalDateTime instant) {
        if (!instant.equals(instantFlux)) return capaciteMaxTransit;
        return Math.max(0, capaciteMaxTransit - fluxCumule);
    }

    /**
     * Vérifie qu'un flux tient dans la capacité restante ; sinon enregistre une alerte de
     * surcharge. Cette méthode ne réserve rien : voir {@link #enregistrerFlux}.
     *
     * @param flux    énergie injectée dans le réseau, pertes comprises (kWh)
     * @param instant instant simulé
     * @throws DepassementCapaciteReseauException si le flux dépasse la capacité restante
     */
    public void verifierCapacite(double flux, LocalDateTime instant)
            throws DepassementCapaciteReseauException {
        double disponible = capaciteRestante(instant);
        if (flux > disponible + TOLERANCE_KWH) {
            signalerAlerte(TypeAlerte.SURCHARGE, flux, instant);
            throw new DepassementCapaciteReseauException(flux, disponible);
        }
    }

    /**
     * Compte un flux qui a réellement transité, et réduit d'autant la capacité restante.
     *
     * @param flux    énergie injectée dans le réseau, pertes comprises (kWh, >= 0)
     * @param instant instant simulé
     */
    public void enregistrerFlux(double flux, LocalDateTime instant) {
        if (flux < 0) throw new IllegalArgumentException("Flux négatif interdit");
        if (!instant.equals(instantFlux)) {
            instantFlux = instant;
            fluxCumule = 0;
        }
        fluxCumule += flux;
    }

    /**
     * Ajoute une alerte à l'historique de la zone.
     *
     * @param type    nature de l'alerte
     * @param flux    énergie concernée (kWh)
     * @param instant instant simulé, et non l'heure de l'ordinateur
     */
    public void signalerAlerte(TypeAlerte type, double flux, LocalDateTime instant) {
        alertes.add(new AlerteReseau(instant, type, flux));
    }
}
