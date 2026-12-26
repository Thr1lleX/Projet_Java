package exceptions;

/**
 * Levée lorsqu'un flux d'énergie dépasse la capacité maximale de transit d'une
 * {@code ZoneReseau}. La transaction concernée passe alors au statut
 * {@code REJETEE_RESEAU} et une {@code AlerteReseau} est enregistrée.
 */
public class DepassementCapaciteReseauException extends EnergieException {

    private final double flux;
    private final double capaciteMax;

    /**
     * @param flux        flux demandé
     * @param capaciteMax capacité maximale de transit de la zone
     */
    public DepassementCapaciteReseauException(double flux, double capaciteMax) {
        super("Capacité réseau dépassée : flux=" + flux + ", capacité max=" + capaciteMax);
        this.flux = flux;
        this.capaciteMax = capaciteMax;
    }

    public double getFlux() { return flux; }
    public double getCapaciteMax() { return capaciteMax; }
}