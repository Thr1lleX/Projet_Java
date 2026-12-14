package Reseau;

import Exceptions.DepassementCapaciteReseauException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Zone du réseau : capacité de transit, pertes, conditions environnementales, alertes. */
public class ZoneReseau {

    private final double capaciteMaxTransit; // kWh par pas de temps
    private final double coefPertes;         // pertes par km, dans [0 ; 1]
    private final ConditionsEnvironnementales conditions;
    private final List<AlerteReseau> alertes = new ArrayList<>();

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

    /** @return fraction d'énergie perdue sur cette distance, bornée à 1 */
    public double calculerPertes(double distance) {
        if (distance < 0) throw new IllegalArgumentException("Distance négative interdite");
        return Math.min(1.0, coefPertes * distance); // TODO : affiner le modèle de pertes
    }

    /**
     * Vérifie qu'un flux passe dans la zone ; sinon enregistre une alerte de surcharge.
     * @throws DepassementCapaciteReseauException si flux > capaciteMaxTransit
     */
    public void verifierCapacite(double flux) throws DepassementCapaciteReseauException {
        if (flux > capaciteMaxTransit) {
            alertes.add(new AlerteReseau(LocalDateTime.now(), TypeAlerte.SURCHARGE, flux));
            // TODO : utiliser l'instant de simulation plutôt que LocalDateTime.now()
            throw new DepassementCapaciteReseauException(flux, capaciteMaxTransit);
        }
    }
}