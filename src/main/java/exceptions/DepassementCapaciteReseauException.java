package exceptions;

/**
 * Levée quand on veut faire passer plus d'énergie que ce que la zone peut encore accepter
 * pendant l'heure. Elle donne la place restante, ce qui permet au marché de réduire l'échange
 * plutôt que de l'abandonner.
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
     * @param capaciteDisponible place encore libre pendant l'heure (kWh)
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
