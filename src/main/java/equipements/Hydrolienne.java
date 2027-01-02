package equipements;

import reseau.ZoneReseau;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Hydrolienne : turbine sous-marine entraînée par les courants de marée.
 * <p>
 * Modèle simplifié (première approximation) : la vitesse du courant suit une
 * sinusoïde de période {@link #PERIODE_MAREE_H} heures, comptée en temps
 * continu
 * depuis {@link #REFERENCE} (pas de remise à zéro à minuit). La puissance vaut
 * :
 * 
 * <pre>
 *   P(t) = puissanceNominale × |sin(2*pi * t / PERIODE_MAREE_H)|^3
 * </pre>
 * <ul>
 * <li>la valeur absolue fait produire la turbine dans les deux sens du courant
 * (flux et reflux) ;</li>
 * <li>le cube traduit que la puissance d'une turbine varie comme le cube de la
 * vitesse du fluide ;</li>
 * <li>la puissance nominale est atteinte au pic du courant, et la production
 * est
 * nulle à l'étale.</li>
 * </ul>
 */
public class Hydrolienne extends SourceProduction {

    /** Origine des temps du modèle de marée. */
    private static final LocalDateTime REFERENCE = LocalDateTime.of(2026, 1, 1, 0, 0);

    /**
     * Période approximative d'une marée semi-diurne, en heures (environ 12 h 25).
     */
    private static final double PERIODE_MAREE_H = 12.42;

    /**
     * Crée une hydrolienne.
     *
     * @param nom               nom de l'équipement (non vide)
     * @param zone              zone réseau de rattachement (non nulle)
     * @param puissanceNominale puissance en kW atteinte au pic du courant,
     *                          strictement positive
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public Hydrolienne(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone, puissanceNominale);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Applique le modèle de marée décrit dans la Javadoc de la classe.
     */
    @Override
    protected double puissanceKw(LocalDateTime instant) {

        double heure = Duration.between(REFERENCE, instant).toSeconds() / 3600.0;

        double phase = 2 * Math.PI * heure / PERIODE_MAREE_H;

        // valeur absolue : la turbine produit dans les deux sens du courant (flux et
        // reflux)
        return getPuissanceNominale() * Math.pow(Math.abs(Math.sin(phase)), 3);
    }
}
