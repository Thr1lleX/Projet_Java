package exceptions;

/**
 * Levée lorsqu'un flux d'énergie dépasse la capacité encore disponible d'une
 * {@code ZoneReseau} pendant un pas de temps. Une {@code AlerteReseau} est enregistrée.
 * Le marché réduit alors l'échange à la capacité restante ou, s'il n'en reste plus,
 * rejette la transaction ({@code REJETEE_RESEAU}).
 */
public class DepassementCapaciteReseauException extends EnergieException {

    /** Flux demandé, en kWh. */
    private final double flux;
    /** Capacité encore libre pendant le pas de temps, en kWh. */
    private final double capaciteDisponible;

    /**
     * Crée l'exception.
     *
     * @param flux               flux demandé (kWh)
     * @param capaciteDisponible capacité encore libre pendant ce pas de temps (kWh)
     */
    public DepassementCapaciteReseauException(double flux, double capaciteDisponible) {
        super("Capacité réseau dépassée : flux=" + flux + ", capacité disponible=" + capaciteDisponible);
        this.flux = flux;
        this.capaciteDisponible = capaciteDisponible;
    }

    /** {@return flux demandé (kWh)} */
    public double getFlux() { return flux; }
    
    /** {@return capacité encore libre pendant ce pas de temps (kWh)} */
    public double getCapaciteDisponible() { return capaciteDisponible; }
}
