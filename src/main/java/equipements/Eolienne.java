package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Éolienne : sa production dépend de la vitesse du vent {@code v} fournie par
 * la
 * zone réseau. Modèle simplifié en 4 plages :
 * <ul>
 * <li>{@code v < ventMin} : 0 kW (vent trop faible pour démarrer) ;</li>
 * <li>{@code ventMin ≤ v < ventNominal} : montée cubique
 * {@code puissanceNominale × ((v − ventMin) / (ventNominal − ventMin))³},
 * qui vaut 0 en {@code ventMin} et la puissance nominale en
 * {@code ventNominal},
 * sans discontinuité ;</li>
 * <li>{@code ventNominal ≤ v < ventMax} : puissance nominale ;</li>
 * <li>{@code v ≥ ventMax} : 0 kW (arrêt de sécurité à la vitesse de
 * coupure).</li>
 * </ul>
 */
public class Eolienne extends SourceProduction {

    /** Vitesse de démarrage, en m/s : en dessous, l'éolienne ne produit pas. */
    private final double ventMin;

    /** Vitesse à partir de laquelle la puissance nominale est atteinte, en m/s. */
    private final double ventNominal;

    /** Vitesse de coupure, en m/s : à partir de cette valeur, arrêt de sécurité. */
    private final double ventMax;

    /**
     * Crée une éolienne.
     *
     * @param nom               nom de l'équipement (non vide)
     * @param zone              zone réseau de rattachement, qui fournit la vitesse
     *                          du vent (non nulle)
     * @param puissanceNominale puissance nominale en kW, strictement positive
     * @param ventMin           vitesse de démarrage, en m/s
     * @param ventNominal       vitesse de puissance nominale, en m/s
     * @param ventMax           vitesse de coupure, en m/s
     * @throws IllegalArgumentException si on n'a pas
     *                                  {@code 0 ≤ ventMin < ventNominal < ventMax},
     *                                  ou si un autre paramètre est invalide
     */
    public Eolienne(String nom, ZoneReseau zone, double puissanceNominale,
            double ventMin, double ventNominal, double ventMax) {
        super(nom, zone, puissanceNominale);
        if (!(0 <= ventMin && ventMin < ventNominal && ventNominal < ventMax)) {
            throw new IllegalArgumentException("Il faut 0 <= ventMin < ventNominal < ventMax");
        }
        this.ventMin = ventMin;
        this.ventNominal = ventNominal;
        this.ventMax = ventMax;
    }

    /**
     * Renvoie la vitesse de démarrage, en m/s.
     *
     * @return la vitesse de démarrage, en m/s
     */
    public double getVentMin() {
        return ventMin;
    }

    /**
     * Renvoie la vitesse à partir de laquelle la puissance nominale est atteinte,
     * en m/s.
     *
     * @return la vitesse à partir de laquelle la puissance nominale est atteinte,
     *         en m/s
     */
    public double getVentNominal() {
        return ventNominal;
    }

    /**
     * Renvoie la vitesse de coupure, en m/s.
     *
     * @return la vitesse de coupure, en m/s
     */
    public double getVentMax() {
        return ventMax;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Applique le modèle en 4 plages décrit dans la Javadoc de la classe, à partir
     * de
     * la vitesse du vent courante de la zone réseau.
     */
    @Override
    protected double puissanceKw(LocalDateTime instant) {
        double v = getFacteursEnvironnementaux().getVitesseVent();
        if (v < ventMin) {
            return 0;
        } else if (v < ventNominal) {
            double ratio = (v - ventMin) / (ventNominal - ventMin);
            return getPuissanceNominale() * Math.pow(ratio, 3);
        } else if (v < ventMax) {
            return getPuissanceNominale();
        } else {
            return 0;
        }
    }
}
