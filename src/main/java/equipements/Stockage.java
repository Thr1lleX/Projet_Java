package equipements;

import interfaces.Stockable;
import reseau.ZoneReseau;

/**
 * Équipement de stockage d'électricité (batterie, véhicule électrique…), avec
 * limite de puissance, pertes et usure.
 * <p>
 * Modèle :
 * <ul>
 *   <li><b>Puissance maximale</b> : un appel à {@link #stocker} ou {@link #destocker}
 *       représente {@link #DUREE_REFERENCE_H} heure ; on ne peut pas échanger plus de
 *       {@code puissanceMax × DUREE_REFERENCE_H} kWh par appel, en charge comme en
 *       décharge.</li>
 *   <li><b>Rendement</b> : le même rendement s'applique à la charge et à la décharge.
 *       Prendre {@code x} kWh au réseau ajoute {@code x × rendement} kWh dans la
 *       batterie ; livrer {@code x} kWh au réseau en retire {@code x / rendement}.
 *       Les quantités échangées avec {@link #stocker} et {@link #destocker} sont
 *       toujours exprimées <b>côté réseau</b>.</li>
 *   <li><b>Usure</b> : on compte des cycles équivalents complets. L'énergie sortie de
 *       la batterie est cumulée, et chaque fois que le cumul atteint la capacité
 *       effective, un cycle est ajouté. La capacité effective vaut
 *       {@code capacite × max(0, 1 − tauxDegradation × nbCycles)} ; si elle passe sous
 *       l'état de charge, celui-ci y est ramené (l'énergie en trop est perdue).</li>
 * </ul>
 */
public abstract class Stockage extends Equipement implements Stockable {

    /**
     * Durée (en heures) représentée par un appel à {@link #stocker} ou
     * {@link #destocker}. Le gestionnaire de simulation multiplie ensuite par le
     * nombre d'heures du pas de temps.
     */
    private static final double DUREE_REFERENCE_H = 1.0;

    /** Capacité nominale (à neuf), en kWh. */
    private final double capacite;

    /** Énergie contenue dans la batterie, en kWh, dans [0 ; capacité effective]. */
    private double etatCharge;

    /** Nombre de cycles équivalents complets effectués. */
    private int nbCycles;

    /** Perte de capacité par cycle, en fraction de la capacité nominale, dans [0 ; 1]. */
    private final double tauxDegradation;

    /** Puissance maximale de charge et de décharge, en kW. */
    private final double puissanceMax;

    /** Rendement de charge et de décharge, dans ]0 ; 1]. */
    private final double rendement;

    /** Énergie sortie de la batterie depuis le dernier cycle compté, en kWh. */
    private double energieDechargeeCumulee;

    /**
     * Crée un équipement de stockage, vide et neuf.
     *
     * @param nom             nom de l'équipement (non vide)
     * @param zone            zone réseau de rattachement (non nulle)
     * @param capacite        capacité nominale en kWh, strictement positive
     * @param tauxDegradation perte de capacité par cycle, dans [0 ; 1]
     * @param puissanceMax    puissance maximale de charge et de décharge en kW,
     *                        strictement positive
     * @param rendement       rendement de charge et de décharge, dans ]0 ; 1]
     * @throws IllegalArgumentException si un paramètre est hors limites
     */
    protected Stockage(
            String nom,
            ZoneReseau zone,
            double capacite,
            double tauxDegradation,
            double puissanceMax,
            double rendement) {

        super(nom, zone);

        if (capacite <= 0)
            throw new IllegalArgumentException("Capacité > 0 requise");

        if (tauxDegradation < 0 || tauxDegradation > 1)
            throw new IllegalArgumentException("Taux dans [0 ; 1]");

        if (puissanceMax <= 0)
            throw new IllegalArgumentException("Puissance maximale > 0 requise");

        if (rendement <= 0 || rendement > 1)
            throw new IllegalArgumentException("Rendement dans ]0 ; 1]");

        this.capacite = capacite;
        this.tauxDegradation = tauxDegradation;
        this.puissanceMax = puissanceMax;
        this.rendement = rendement;

        this.energieDechargeeCumulee = 0;
        this.etatCharge = 0;
        this.nbCycles = 0;
    }

    /**
     * Renvoie la capacité nominale (à neuf), en kWh.
     *
     * @return la capacité nominale, en kWh
     */
    public double getCapacite() {
        return capacite;
    }

    /**
     * Renvoie l'énergie contenue dans la batterie, en kWh.
     *
     * @return l'état de charge, en kWh
     */
    public double getEtatCharge() {
        return etatCharge;
    }

    /**
     * Renvoie le nombre de cycles équivalents complets effectués.
     *
     * @return le nombre de cycles
     */
    public int getNbCycles() {
        return nbCycles;
    }

    /**
     * Renvoie la perte de capacité par cycle, dans [0 ; 1].
     *
     * @return le taux de dégradation par cycle
     */
    public double getTauxDegradation() {
        return tauxDegradation;
    }

    /**
     * Renvoie la puissance maximale de charge et de décharge, en kW.
     *
     * @return la puissance maximale, en kW
     */
    public double getPuissanceMax() {
        return puissanceMax;
    }

    /**
     * Renvoie le rendement de charge et de décharge, dans ]0 ; 1].
     *
     * @return le rendement
     */
    public double getRendement() {
        return rendement;
    }

    /**
     * Renvoie la capacité utile après usure :
     * {@code capacite × max(0, 1 − tauxDegradation × nbCycles)}.
     *
     * @return la capacité effective, en kWh (0 si la batterie est hors d'usage)
     */
    public double getCapaciteEffective() {
        return capacite * Math.max(0.0, 1.0 - tauxDegradation * nbCycles);
    }

    /**
     * {@inheritDoc}
     * <p>
     * {@code qte} est l'énergie proposée par le réseau. L'énergie acceptée est limitée
     * par la puissance maximale et par la place restante (compte tenu du rendement) ;
     * la batterie gagne {@code acceptée × rendement}.
     *
     * @param qte énergie proposée par le réseau, en kWh, positive ou nulle
     * @return l'énergie réellement prise au réseau, en kWh
     * @throws IllegalArgumentException si {@code qte} est négative
     */
    @Override
    public double stocker(double qte) {
        if (qte < 0) {
            throw new IllegalArgumentException("Quantité négative");
        }
        double placeRestante = getCapaciteEffective() - etatCharge;
        double energieAcceptee = Math.min(
                qte,
                Math.min(
                        puissanceMax * DUREE_REFERENCE_H,
                        placeRestante / rendement));
        etatCharge = Math.min(
                etatCharge + energieAcceptee * rendement,
                getCapaciteEffective());
        return energieAcceptee;

    }

    /**
     * Compte les cycles équivalents complets à partir de l'énergie déchargée cumulée,
     * puis ramène l'état de charge à la capacité effective s'il la dépasse. Ne boucle
     * pas indéfiniment si la capacité effective est tombée à 0.
     */
    private void compter() {
        while (getCapaciteEffective() > 0
                && energieDechargeeCumulee >= getCapaciteEffective()) {

            energieDechargeeCumulee -= getCapaciteEffective();
            nbCycles++;
        }

        if (etatCharge > getCapaciteEffective()) {
            etatCharge = getCapaciteEffective();
        }

    }

    /**
     * {@inheritDoc}
     * <p>
     * {@code qte} est l'énergie demandée par le réseau. L'énergie livrée est limitée
     * par la puissance maximale et par ce que l'état de charge permet de livrer
     * ({@code etatCharge × rendement}) ; la batterie perd {@code livrée / rendement},
     * quantité qui compte pour l'usure.
     *
     * @param qte énergie demandée par le réseau, en kWh, positive ou nulle
     * @return l'énergie réellement livrée au réseau, en kWh
     * @throws IllegalArgumentException si {@code qte} est négative
     */
    @Override
    public double destocker(double qte) {
        if (qte < 0) {
            throw new IllegalArgumentException("Quantité négative");
        }
        double maximumLivrable = etatCharge * rendement;
        double energieLivree = Math.min(qte, Math.min(puissanceMax * DUREE_REFERENCE_H, maximumLivrable));

        etatCharge = Math.max(
                0,
                etatCharge - energieLivree / rendement);
        energieDechargeeCumulee += energieLivree / rendement;
        compter();
        return energieLivree;

    }

    /**
     * {@inheritDoc}
     *
     * @return l'état de charge, en kWh
     */
    @Override
    public double niveauStock() {
        return etatCharge;
    }
}
