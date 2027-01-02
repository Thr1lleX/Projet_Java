package equipements;

import java.time.LocalDateTime;

import interfaces.Producteur;
import reseau.ZoneReseau;

/**
 * Équipement qui produit de l'électricité (panneau solaire, éolienne, hydrolienne,
 * cogénération…).
 * <p>
 * Cette classe applique le patron <b>Méthode template</b> : {@link #produireEnergie}
 * est écrite une seule fois ici et enchaîne toujours les mêmes étapes :
 * <ol>
 *   <li>appel de {@link #puissanceKw}, propre à chaque sous-classe (puissance en kW) ;</li>
 *   <li>seuillage entre 0 et {@link #capaciteProduction()} pour rester physique ;</li>
 *   <li>multiplication par {@link #DUREE_REFERENCE_H} pour obtenir une énergie en kWh.</li>
 * </ol>
 * {@code produireEnergie} est {@code final} : une sous-classe ne peut pas contourner
 * le seuillage ni la conversion en énergie.
 */
public abstract class SourceProduction extends Equipement implements Producteur {

    /**
     * Durée de référence (en heures) sur laquelle {@link #produireEnergie} convertit
     * une puissance en énergie. Le gestionnaire de simulation multiplie ensuite
     * par le nombre d'heures du pas de temps.
     */
    protected static final double DUREE_REFERENCE_H = 1.0;

    /** Puissance nominale (maximale) de l'équipement, en kW. */
    private final double puissanceNominale;

    /**
     * Crée une source de production.
     *
     * @param nom               nom de l'équipement (non vide)
     * @param zone              zone réseau de rattachement, qui fournit les conditions
     *                          environnementales (non nulle)
     * @param puissanceNominale puissance nominale en kW, strictement positive
     * @throws IllegalArgumentException si la puissance nominale est négative ou nulle,
     *                                  ou si le nom ou la zone sont invalides
     */
    protected SourceProduction(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone);
        if (puissanceNominale <= 0)
            throw new IllegalArgumentException("Puissance nominale > 0 requise");
        this.puissanceNominale = puissanceNominale;
    }

    /**
     * Renvoie la puissance nominale de l'équipement, en kW.
     *
     * @return la puissance nominale de l'équipement, en kW
     */
    public double getPuissanceNominale() {
        return puissanceNominale;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Pour une source de production, la capacité est sa puissance nominale.
     */
    @Override
    public double capaciteProduction() {
        return puissanceNominale;
    }

    /**
     * Calcule la puissance électrique brute de l'équipement à un instant donné,
     * selon son modèle physique propre.
     * <p>
     * Il est inutile de borner le résultat : {@link #produireEnergie} le ramène
     * entre 0 et {@link #capaciteProduction()}.
     *
     * @param instant instant de simulation (utile aux modèles qui dépendent de l'heure)
     * @return la puissance produite, en kW
     */
    protected abstract double puissanceKw(LocalDateTime instant);

    /**
     * Calcule l'énergie produite sur {@link #DUREE_REFERENCE_H} heure à partir de
     * l'instant donné : puissance de {@link #puissanceKw}, seuillée entre 0 et
     * {@link #capaciteProduction()}, multipliée par {@link #DUREE_REFERENCE_H}.
     *
     * @param instant instant de simulation
     * @return l'énergie produite, en kWh, comprise entre 0 et
     *         {@code capaciteProduction() × DUREE_REFERENCE_H}
     */
    @Override
    public final double produireEnergie(LocalDateTime instant) {

        double puissance = puissanceKw(instant);

        puissance = Math.max(0, Math.min(puissance, capaciteProduction()));

        return puissance * DUREE_REFERENCE_H;
    }
}
