package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Lave-linge dont le cycle consomme une puissance constante pendant une durée fixe.
 * <p>
 * Modèle : à chaque heure active, l'appareil consomme
 * {@code puissanceConsommee × fraction}, où la fraction est la part de l'heure encore
 * occupée par le cycle (1, ou moins pour la dernière heure). Par exemple, un cycle
 * de 1 h 30 donne deux appels : une heure pleine, puis une demi-heure. À la fin du
 * cycle, l'appareil s'arrête et le temps écoulé est remis à zéro.
 * <p>
 * <b>Approximation :</b> les différentes phases d'un vrai cycle (chauffe, lavage,
 * essorage) ne consomment pas la même puissance ; ici, elle est supposée constante.
 * <p>
 * <b>Comportement :</b> un {@link #desactiver()} en cours de cycle met le cycle en
 * pause ; il reprendra où il en était à la prochaine activation.
 */
public class LaveLinge extends ApplianceProgrammable {

    /** Durée d'un cycle (h), strictement positive. */
    private final double dureeCycle; // heures
    /** Temps déjà effectué dans le cycle en cours (h). */
    private double tempsEcoule;

    /**
     * Crée un lave-linge arrêté, sans cycle programmé.
     *
     * @param nom                nom de l'équipement
     * @param zone               zone réseau de rattachement
     * @param puissanceConsommee puissance électrique pendant le cycle (kW),
     *                           strictement positive
     * @param dureeCycle         durée d'un cycle (h), strictement positive
     * @throws IllegalArgumentException si la durée du cycle n'est pas strictement
     *                                  positive
     */
    public LaveLinge(
            String nom,
            ZoneReseau zone,
            double puissanceConsommee,
            double dureeCycle) {

        super(nom, zone, puissanceConsommee);

        if (dureeCycle <= 0)
            throw new IllegalArgumentException("Durée de cycle invalide");

        this.dureeCycle = dureeCycle;
        this.tempsEcoule = 0;

    }

    /**
     * Déclenche le démarrage programmé éventuel, puis fait avancer le cycle d'au plus
     * une heure. Arrête l'appareil à la fin du cycle.
     *
     * @param instant début de l'heure considérée
     * @return puissance moyenne sur l'heure (kW), 0 si l'appareil est arrêté
     */
    @Override
    protected double puissanceKwConso(LocalDateTime instant) {

        demarrageProgramme(instant);

        if (!estActif()) {
            return 0;
        }

        double fraction = Math.min(1.0, dureeCycle - tempsEcoule);

        double puissance = getPuissanceConsommee() * fraction;

        tempsEcoule += fraction;

        if (tempsEcoule >= dureeCycle) {
            desactiver();

            tempsEcoule = 0;
        }

        return puissance;
    }

    /**
     * Énergie nécessaire pour terminer le cycle : en cours ou programmé, c'est
     * {@code puissanceConsommee × (dureeCycle − tempsEcoule)} ; sans cycle, 0. Un
     * cycle programmé mais pas encore démarré compte donc pour un cycle complet.
     *
     * @return besoin d'énergie (kWh)
     */
    @Override
    public double besoinEnergie() {

        if (!estActif() && getInstantProgramme() == null) {
            return 0;
        }

        return getPuissanceConsommee() * (dureeCycle - tempsEcoule);
    }
}
