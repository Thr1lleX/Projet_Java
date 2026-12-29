package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Pompe à chaleur qui chauffe un logement à partir de l'air extérieur.
 * <p>
 * Modèle :
 * <ul>
 *   <li><b>Besoin thermique</b> : linéaire en l'écart de température,
 *       {@code P_th = kLogement × max(0, T_consigne − T_ext)}. Il est nul quand il fait
 *       plus chaud dehors que la consigne.</li>
 *   <li><b>Coefficient de performance</b> : linéaire en la température extérieure,
 *       {@code COP = copReference + a × (T_ext − T_reference)}, avec un plancher à 1
 *       par grand froid : la pompe à chaleur se comporte alors comme un radiateur
 *       électrique.</li>
 *   <li><b>Puissance électrique</b> : {@code P_th / COP}, plafonnée par
 *       {@link SourceConsommation} à la puissance maximale de l'appareil.</li>
 * </ul>
 * La température extérieure est celle de la zone réseau, supposée constante sur
 * l'heure.
 * <p>
 * <b>Limites :</b> l'inertie thermique du logement n'est pas modélisée (la consigne
 * est supposée tenue à chaque heure), et une pompe à chaleur programmée mais pas
 * encore démarrée a un besoin nul.
 */
public class PompeAChaleur extends ApplianceProgrammable {

    // Paramètres physiques
    /** COP à la température de référence (sans unité), au moins 1. */
    private final double copReference;
    /** Température de consigne du logement (°C). */
    private final double temperatureConsigne; // °C
    /** Température extérieure à laquelle le COP vaut {@code copReference} (°C). */
    private final double temperatureReference; // °C
    /** Variation du COP par degré de température extérieure (1/K). */
    private final double a;
    /** Coefficient de déperdition thermique du logement (kW/K), positif ou nul. */
    private final double kLogement; // coefficient de pertes kW/K

    /**
     * Crée une pompe à chaleur arrêtée.
     *
     * @param nom                  nom de l'équipement
     * @param zone                 zone réseau de rattachement, qui fournit la
     *                             température extérieure
     * @param puissanceConsommee   puissance électrique maximale (kW), strictement
     *                             positive
     * @param copReference         COP à la température de référence, au moins 1
     * @param a                    variation du COP par degré (1/K)
     * @param temperatureConsigne  température de consigne du logement (°C)
     * @param temperatureReference température de référence du COP (°C)
     * @param kLogement            coefficient de déperdition du logement (kW/K),
     *                             positif ou nul
     * @throws IllegalArgumentException si {@code kLogement < 0} ou
     *                                  {@code copReference < 1}
     */
    public PompeAChaleur(String nom, ZoneReseau zone, double puissanceConsommee,
            double copReference, double a, double temperatureConsigne, double temperatureReference, double kLogement) {
        super(nom, zone, puissanceConsommee);
        this.copReference = copReference;
        this.a = a;
        this.temperatureConsigne = temperatureConsigne;
        this.temperatureReference = temperatureReference;
        this.kLogement = kLogement;

        if (kLogement < 0)
            throw new IllegalArgumentException("Valeur de kLogement non physique");
        if (copReference < 1)
            throw new IllegalArgumentException("Valeur de copReference non physique");

    }

    /** {@return puissance thermique nécessaire au logement (kW)} */
    private double puissanceThermique() {
        double T_ext = getFacteursEnvironnementaux().getTemperature();
        return kLogement * Math.max(0, temperatureConsigne - T_ext);
    }

    /** {@return COP à la température extérieure courante, au moins 1} */
    private double cop() {
        double T_ext = getFacteursEnvironnementaux().getTemperature();
        return Math.max(1, copReference + a * (T_ext - temperatureReference));
    }

    /**
     * Déclenche le démarrage programmé éventuel, puis renvoie {@code P_th / COP} si
     * la pompe à chaleur est active, 0 sinon.
     *
     * @param instant début de l'heure considérée
     * @return puissance électrique appelée (kW), avant plafonnement
     */
    @Override
    protected double puissanceKwConso(LocalDateTime instant) {
        demarrageProgramme(instant);
        if (!estActif()) {
            return 0;
        } else {
            return puissanceThermique() / cop();
        }

    }

    /**
     * Énergie électrique nécessaire pour tenir la consigne pendant une heure, aux
     * conditions extérieures courantes. Nulle si la pompe à chaleur est arrêtée.
     * Contrairement à {@link #consommerEnergie}, ce besoin n'est pas plafonné à la
     * puissance maximale.
     *
     * @return besoin d'énergie (kWh)
     */
    @Override
    public double besoinEnergie() {
        if (!estActif()) {
            return 0;
        } else {

            return puissanceThermique() / cop() * DUREE_REFERENCE_H;
        }
    }
}
