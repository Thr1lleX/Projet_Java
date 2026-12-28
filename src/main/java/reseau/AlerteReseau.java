package reseau;

import java.time.LocalDateTime;

/** Alerte immuable émise par une {@link ZoneReseau} (ex. surcharge). */
public final class AlerteReseau {

    private final LocalDateTime horodatage;
    private final TypeAlerte type;
    private final double fluxConcerne;

    public AlerteReseau(LocalDateTime horodatage, TypeAlerte type, double fluxConcerne) {
        if (horodatage == null || type == null) {
            throw new IllegalArgumentException("Horodatage et type obligatoires");
        }
        this.horodatage = horodatage;
        this.type = type;
        this.fluxConcerne = fluxConcerne;
    }

    public LocalDateTime getHorodatage() { return horodatage; }
    public TypeAlerte getType() { return type; }
    public double getFluxConcerne() { return fluxConcerne; }
}
