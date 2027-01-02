package reseau;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Alerte immuable émise par une {@link ZoneReseau} (ex. surcharge). */
public final class AlerteReseau implements Serializable {

    /** Instant simulé de l'alerte. */
    private final LocalDateTime horodatage;
    /** Nature de l'alerte. */
    private final TypeAlerte type;
    /** Énergie concernée, en kWh. */
    private final double fluxConcerne;

    /**
     * Crée une alerte.
     *
     * @param horodatage   instant simulé de l'alerte
     * @param type         nature de l'alerte
     * @param fluxConcerne énergie concernée, en kWh
     * @throws IllegalArgumentException si l'horodatage ou le type est nul
     */
    public AlerteReseau(LocalDateTime horodatage, TypeAlerte type, double fluxConcerne) {
        if (horodatage == null || type == null) {
            throw new IllegalArgumentException("Horodatage et type obligatoires");
        }
        this.horodatage = horodatage;
        this.type = type;
        this.fluxConcerne = fluxConcerne;
    }

    /** {@return l'instant simulé de l'alerte} */
    public LocalDateTime getHorodatage() { return horodatage; }

    /** {@return la nature de l'alerte} */
    public TypeAlerte getType() { return type; }

    /** {@return l'énergie concernée, en kWh} */
    public double getFluxConcerne() { return fluxConcerne; }
}
