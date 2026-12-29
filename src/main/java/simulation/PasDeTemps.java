package simulation;

import java.time.Duration;

/** Granularité temporelle de la simulation. */
public enum PasDeTemps {
    /** Une heure. */
    HEURE(Duration.ofHours(1)),
    /** Un jour, simulé heure par heure. */
    JOUR(Duration.ofDays(1));

    /** Durée simulée par un pas. */
    private final Duration duree;

    /** Associe une durée au pas. */
    PasDeTemps(Duration duree) {
        this.duree = duree;
    }

    /** {@return la durée simulée par un pas} */
    public Duration getDuree() {
        return duree;
    }
}
