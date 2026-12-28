package equipements;

import java.time.LocalDateTime;

import interfaces.Consommateur;
import reseau.ZoneReseau;

/**
 * Équipement qui consomme de l'énergie électrique sur le réseau local.
 * <p>
 * Le calcul suit le patron <i>méthode template</i> : {@link #consommerEnergie} est
 * écrite une seule fois et ne peut pas être redéfinie. Elle demande à la sous-classe
 * la puissance appelée ({@link #puissanceKwConso}), la borne entre 0 et la puissance
 * maximale de l'appareil, puis la convertit en énergie sur une heure.
 * <p>
 * <b>Contrat pour les sous-classes :</b> {@link #puissanceKwConso} peut mettre à jour
 * l'état de l'appareil (temps écoulé, température...). Comme le plafonnement a lieu
 * <i>après</i> cet appel, la sous-classe doit elle-même respecter
 * {@link #getPuissanceConsommee()} lorsqu'elle met son état à jour, sinon son état ne
 * correspondrait plus à l'énergie réellement consommée.
 */
public abstract class SourceConsommation extends Equipement implements Consommateur {

    /** Puissance électrique maximale de l'appareil (kW), strictement positive. */
    private final double puissanceConsommee;

    /** Durée représentée par un appel à {@link #consommerEnergie} (h). */
    protected static final double DUREE_REFERENCE_H = 1.0;

    /**
     * Crée un consommateur rattaché à une zone réseau.
     *
     * @param nom                nom de l'équipement
     * @param zone               zone réseau de rattachement
     * @param puissanceConsommee puissance électrique maximale (kW), strictement positive
     * @throws IllegalArgumentException si la puissance n'est pas strictement positive
     */
    protected SourceConsommation(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone);
        if (puissanceConsommee <= 0)
            throw new IllegalArgumentException("Puissance > 0 requise");
        this.puissanceConsommee = puissanceConsommee;
    }

    /**
     * Puissance électrique maximale de l'appareil.
     *
     * @return puissance maximale (kW)
     */
    public double getPuissanceConsommee() {
        return puissanceConsommee;
    }

    /**
     * Puissance électrique appelée par l'appareil pendant l'heure qui commence à
     * {@code instant}. Peut mettre à jour l'état de l'appareil (voir le contrat de la
     * classe).
     *
     * @param instant début de l'heure considérée
     * @return puissance appelée (kW), avant plafonnement
     */
    protected abstract double puissanceKwConso(LocalDateTime instant);

    /**
     * Énergie consommée pendant une heure : la puissance de
     * {@link #puissanceKwConso}, bornée entre 0 et {@link #getPuissanceConsommee()},
     * multipliée par {@link #DUREE_REFERENCE_H}. Pour un pas de simulation plus long,
     * c'est à l'appelant de multiplier par le nombre d'heures.
     *
     * @param instant début de l'heure considérée
     * @return énergie consommée (kWh), jamais négative
     */
    @Override
    public final double consommerEnergie(LocalDateTime instant) {
        double puissance = puissanceKwConso(instant);

        puissance = Math.max(0, Math.min(puissance, puissanceConsommee));

        return puissance * DUREE_REFERENCE_H;
    }

    /**
     * Énergie dont l'appareil a besoin, selon son état courant. N'appelle pas
     * {@link #puissanceKwConso} et ne modifie pas l'état de l'appareil.
     *
     * @return besoin d'énergie (kWh), jamais négatif
     */
    @Override
    public abstract double besoinEnergie();

}
