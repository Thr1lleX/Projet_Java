package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Chauffe-eau électrique à accumulation : un ballon d'eau chaude qui refroidit et
 * que l'on réchauffe jusqu'à une température de consigne.
 * <p>
 * Modèle, pour chaque heure, dans cet ordre :
 * <ol>
 *   <li><b>Pertes thermiques</b> (loi de Newton) :
 *       {@code T −= k × (T − T_ambiante)}.</li>
 *   <li><b>Soutirage</b> : le volume utilisé est remplacé par de l'eau froide,
 *       {@code T −= (V_utilisé / V_ballon) × (T − T_froide)}.</li>
 *   <li><b>Réchauffe</b>, si l'appareil est actif : l'énergie nécessaire pour revenir
 *       à la consigne est {@code V_ballon × c × (T_consigne − T)}, avec
 *       {@code c = 1,163 Wh/(L·K)}. Elle est plafonnée à la puissance maximale sur une
 *       heure. Si elle ne suffit pas, le ballon garde la température atteinte et
 *       continue à l'heure suivante.</li>
 * </ol>
 * Les pertes et le soutirage s'appliquent même quand l'appareil est arrêté.
 * <p>
 * <b>Approximations :</b> les trois phénomènes sont appliqués l'un après l'autre et
 * non simultanément, la température du ballon est supposée homogène, et le volume
 * soutiré est une moyenne horaire constante.
 */
public class ChauffeEau extends ApplianceProgrammable {
    /** Capacité thermique volumique de l'eau (Wh/(L·K)). */
    private static final double CAPA_THERMIQUE_EAU = 1.163; // Wh/(L·K)

    // Paramètres physiques
    /** Volume du ballon (L), strictement positif. */
    private final double volumeBallon; // L
    /** Température de consigne de l'eau (°C). */
    private final double temperatureConsigne; // °C
    /** Température de l'eau froide du réseau (°C). */
    private final double temperatureFroide; // °C
    /** Volume d'eau chaude soutiré par heure (L/h), entre 0 et le volume du ballon. */
    private final double volumeUtiliseParHeure; // L/h
    /** Coefficient de pertes thermiques par heure (sans unité), entre 0 et 1. */
    private final double k; // coefficient de pertes / h
    /** Température de la pièce où se trouve le ballon (°C). */
    private final double temperatureAmbiante; // °C

    // État du chauffe-eau
    /** Température courante de l'eau du ballon (°C), initialement la consigne. */
    private double temperature; // °C

    /**
     * Crée un chauffe-eau arrêté, dont le ballon est à la température de consigne.
     *
     * @param nom                   nom de l'équipement
     * @param zone                  zone réseau de rattachement
     * @param puissanceConsommee    puissance électrique maximale (kW), strictement
     *                              positive
     * @param volumeBallon          volume du ballon (L), strictement positif
     * @param temperatureConsigne   température de consigne (°C)
     * @param temperatureFroide     température de l'eau froide (°C)
     * @param volumeUtiliseParHeure volume soutiré par heure (L/h), entre 0 et
     *                              {@code volumeBallon}
     * @param k                     coefficient de pertes par heure, entre 0 et 1
     * @param temperatureAmbiante   température de la pièce (°C)
     * @throws IllegalArgumentException si le volume, {@code k} ou le volume soutiré
     *                                  sont hors de leurs bornes
     */
    public ChauffeEau(String nom,
            ZoneReseau zone,
            double puissanceConsommee,
            double volumeBallon,
            double temperatureConsigne,
            double temperatureFroide,
            double volumeUtiliseParHeure,
            double k,
            double temperatureAmbiante) {

        super(nom, zone, puissanceConsommee);
        if (volumeBallon <= 0)
            throw new IllegalArgumentException("volume de ballon invalide");
        if (k > 1 || k < 0)
            throw new IllegalArgumentException("Valeur de k non physique");
        if (volumeUtiliseParHeure > volumeBallon || volumeUtiliseParHeure < 0)
            throw new IllegalArgumentException("Valeur de volume utilisé non cohérente");

        this.volumeBallon = volumeBallon;
        this.temperatureConsigne = temperatureConsigne;
        this.temperatureFroide = temperatureFroide;
        this.volumeUtiliseParHeure = volumeUtiliseParHeure;
        this.k = k;
        this.temperatureAmbiante = temperatureAmbiante;

        this.temperature = temperatureConsigne;

    }

    /**
     * Applique une heure de pertes et de soutirage, puis, si l'appareil est actif,
     * réchauffe le ballon avec au plus la puissance maximale.
     *
     * @param instant début de l'heure considérée
     * @return puissance moyenne de réchauffe sur l'heure (kW), 0 si l'appareil est
     *         arrêté
     */
    @Override
    protected double puissanceKwConso(LocalDateTime instant) {

        demarrageProgramme(instant);
        temperature -= k * (temperature - temperatureAmbiante);

        temperature -= (volumeUtiliseParHeure / volumeBallon) * (temperature - temperatureFroide);

        if (!estActif()) {
            return 0;
        }
        double energieNecessaire = Math.max(0,
                volumeBallon * CAPA_THERMIQUE_EAU
                        * (temperatureConsigne - temperature) / 1000.0);

        double energieFournie = Math.min(
                energieNecessaire,
                getPuissanceConsommee() * DUREE_REFERENCE_H);

        temperature += energieFournie * 1000.0
                / (volumeBallon * CAPA_THERMIQUE_EAU);

        return energieFournie / DUREE_REFERENCE_H;
    }

    /**
     * Énergie nécessaire pour ramener le ballon à la consigne depuis sa température
     * courante, que l'appareil soit actif ou non. Ne tient pas compte des pertes et
     * du soutirage de l'heure à venir.
     *
     * @return besoin d'énergie (kWh), jamais négatif
     */
    @Override
    public double besoinEnergie() {

        return Math.max(0,
                volumeBallon * CAPA_THERMIQUE_EAU
                        * (temperatureConsigne - temperature) / 1000.0);
    }

}
