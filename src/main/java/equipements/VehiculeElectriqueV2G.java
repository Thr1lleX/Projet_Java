package equipements;

import interfaces.Consommateur;
import interfaces.Pilotable;
import interfaces.Producteur;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Véhicule électrique bidirectionnel (<i>Vehicle-to-Grid</i>) : quand il est branché,
 * il peut se charger sur le réseau local ou y réinjecter l'énergie de sa batterie.
 * La batterie (puissance maximale, rendement, usure) est gérée par {@link Stockage}.
 * <p>
 * Règles :
 * <ul>
 *   <li><b>Branchement</b> : {@link #activer()} / {@link #desactiver()} branchent et
 *       débranchent le véhicule. Débranché, il ne charge ni n'injecte.</li>
 *   <li><b>Réserve minimale</b> : énergie nécessaire au trajet du conducteur (au moins
 *       un aller-retour domicile-travail). L'injection ne descend jamais sous ce
 *       niveau.</li>
 *   <li><b>Heure de départ</b> : fixée par {@link #reprogrammer(LocalDateTime)}. À
 *       partir de cet instant, le véhicule est considéré parti : il est débranché et
 *       l'heure de départ est effacée (déclenchement unique). {@link #besoinReserve()}
 *       permet au gestionnaire de recharger en priorité un véhicule sous sa réserve
 *       avant son départ.</li>
 *   <li><b>Décision</b> : le véhicule ne choisit pas entre charger et injecter ; c'est
 *       le gestionnaire de la communauté qui appelle {@link #charger} ou
 *       {@link #injecter}, avec la quantité voulue.</li>
 * </ul>
 * <b>Effet de bord :</b> le départ est détecté lors d'une charge ou d'une injection. Tant
 * qu'aucune des deux n'a été demandée après l'heure de départ, {@link #estActif()} renvoie encore {@code true}.
 * <p>
 * <b>Cas limite :</b> si l'usure fait passer la capacité effective sous la réserve
 * minimale, la réserve ne peut plus être atteinte.
 */
public class VehiculeElectriqueV2G extends Stockage implements Producteur, Consommateur, Pilotable {

    /** {@code true} si le véhicule est branché. */
    private boolean actif = false;

    /** Heure de départ prévue, ou {@code null} si aucun départ n'est programmé. */
    private LocalDateTime instantProgramme;

    /** Réserve minimale à conserver dans la batterie pour le trajet, en kWh. */
    private final double reserveMin;

    /**
     * Crée un véhicule, débranché, batterie vide, sans départ programmé.
     *
     * @param nom             nom de l'équipement (non vide)
     * @param zone            zone réseau de rattachement (non nulle)
     * @param capacite        capacité nominale de la batterie en kWh, strictement positive
     * @param tauxDegradation perte de capacité par cycle, dans [0 ; 1]
     * @param puissanceMax    puissance maximale de charge et d'injection en kW,
     *                        strictement positive
     * @param rendement       rendement de charge et de décharge, dans ]0 ; 1]
     * @param reserveMin      réserve minimale pour le trajet en kWh, dans [0 ; capacite]
     * @throws IllegalArgumentException si un paramètre est hors limites
     */
    public VehiculeElectriqueV2G(String nom, ZoneReseau zone, double capacite, double tauxDegradation,
            double puissanceMax, double rendement, double reserveMin) {
        super(nom, zone, capacite, tauxDegradation, puissanceMax, rendement);

        if (reserveMin < 0 || reserveMin > capacite) {
            throw new IllegalArgumentException("la reserve minimale n'est pas bornée correctement");
        }
        this.reserveMin = reserveMin;
    }

    /**
     * Renvoie la réserve minimale à conserver pour le trajet, en kWh.
     *
     * @return la réserve minimale, en kWh
     */
    public double getReserveMin() {
        return reserveMin;
    }

    /**
     * Si l'heure de départ est atteinte, débranche le véhicule et efface l'heure de
     * départ (déclenchement unique).
     *
     * @param instant instant de simulation courant
     */
    private void verifierDepart(LocalDateTime instant) {
        if (instantProgramme != null && !instant.isBefore(instantProgramme)) {
            actif = false;
            instantProgramme = null;
        }
    }

    // --- Producteur (décharge vers le réseau) ---

    /**
     * Injecte dans le réseau, sur une heure, l'énergie disponible au-dessus de la
     * réserve minimale, dans la limite de la puissance maximale.
     *
     * @param instant instant de simulation (sert à détecter le départ)
     * @return l'énergie livrée au réseau, en kWh (0 si le véhicule est débranché ou
     *         sous sa réserve)
     */
    @Override
    public double produireEnergie(LocalDateTime instant) {
        return injecter(instant, Double.MAX_VALUE);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Pour le véhicule, c'est sa puissance maximale d'injection.
     *
     * @return la puissance maximale, en kW
     */
    @Override
    public double capaciteProduction() {
        return getPuissanceMax();
    }

    // --- Consommateur (charge) ---

    /**
     * Charge le véhicule sur le réseau, sur une heure, jusqu'à remplir la batterie,
     * dans la limite de la puissance maximale.
     *
     * @param instant instant de simulation (sert à détecter le départ)
     * @return l'énergie prise au réseau, en kWh (0 si le véhicule est débranché)
     */
    @Override
    public double consommerEnergie(LocalDateTime instant) {
        return charger(instant, besoinEnergie());
    }

    /**
     * Renvoie l'énergie à prendre au réseau pour remplir complètement la batterie,
     * compte tenu du rendement : {@code (capaciteEffective − etatCharge) / rendement}.
     *
     * @return le besoin de charge, côté réseau, en kWh (jamais négatif)
     */
    @Override
    public double besoinEnergie() {
        return Math.max(
                0,
                (getCapaciteEffective() - getEtatCharge()) / getRendement());
    }

    // --- Pilotable ---

    /** Branche le véhicule : il peut désormais charger ou injecter. */
    @Override
    public void activer() {
        actif = true;
    }

    /** Débranche le véhicule. L'heure de départ éventuelle reste programmée. */
    @Override
    public void desactiver() {
        actif = false;
    }

    /**
     * Programme l'heure de départ du véhicule. Une nouvelle programmation remplace la
     * précédente.
     *
     * @param instant heure de départ prévue
     * @throws IllegalArgumentException si {@code instant} est nul
     */
    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null)
            throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }

    /**
     * Renvoie {@code true} si le véhicule est branché.
     *
     * @return {@code true} si le véhicule est branché
     */
    public boolean estActif() {
        return actif;
    }

    /**
     * Renvoie l'heure de départ prévue, ou {@code null} s'il n'y en a pas.
     *
     * @return l'heure de départ prévue, ou {@code null}
     */
    public LocalDateTime getInstantProgramme() {
        return instantProgramme;
    }

    /**
     * Renvoie l'énergie à prendre au réseau pour atteindre la réserve minimale,
     * compte tenu du rendement : {@code (reserveMin − etatCharge) / rendement}. Le
     * gestionnaire s'en sert pour recharger en priorité un véhicule sous sa réserve
     * avant son départ.
     *
     * @return le besoin pour atteindre la réserve, côté réseau, en kWh (0 si la réserve
     *         est déjà atteinte)
     */
    public double besoinReserve() {
        return Math.max(
                0,
                (reserveMin - getEtatCharge()) / getRendement());
    }

    // --- Pilotage par le gestionnaire (quantité limitée) ---

    /**
     * Injecte dans le réseau, sur une heure, au plus la quantité demandée, sans
     * descendre sous la réserve minimale ni dépasser la puissance maximale.
     *
     * @param instant  instant de simulation (sert à détecter le départ)
     * @param quantite énergie demandée par le réseau, en kWh, positive ou nulle
     * @return l'énergie livrée au réseau, en kWh (0 si le véhicule est débranché ou
     *         sous sa réserve)
     */
    public double injecter(LocalDateTime instant, double quantite) {
        verifierDepart(instant);
        if (!actif) {
            return 0;
        }
        double energieDisponible = Math.max(0, getEtatCharge() - reserveMin);
        double energieLivrable = energieDisponible * getRendement();

        return destocker(Math.min(energieLivrable, quantite));
    }

    /**
     * Charge le véhicule, sur une heure, avec au plus la quantité proposée, dans la
     * limite de la puissance maximale et de la place restante.
     *
     * @param instant  instant de simulation (sert à détecter le départ)
     * @param quantite énergie proposée par le réseau, en kWh, positive ou nulle
     * @return l'énergie prise au réseau, en kWh (0 si le véhicule est débranché)
     */
    public double charger(LocalDateTime instant, double quantite) {
        verifierDepart(instant);
        if (!actif) {
            return 0;
        }
        return stocker(quantite);
    }
}
