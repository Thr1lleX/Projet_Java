package simulation;

import java.time.Duration;

/** Granularité temporelle de la simulation. */
public enum PasDeTemps {
    HEURE(Duration.ofHours(1)),
    JOUR(Duration.ofDays(1));

    private final Duration duree;

    PasDeTemps(Duration duree) {
        this.duree = duree;
    }

    public Duration getDuree() {
        return duree;
    }
}
