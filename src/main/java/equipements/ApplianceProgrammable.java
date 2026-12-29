package equipements;

import interfaces.Pilotable;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Appareil dont le démarrage peut être programmé, puis décalé selon le prix de
 * l'énergie.
 * <p>
 * Règles :
 * <ul>
 *   <li><b>Lancement d'un cycle</b> : l'utilisateur fixe, à chaque cycle, un début
 *       souhaité et une heure limite de démarrage avec
 *       {@link #programmerCycle(LocalDateTime, LocalDateTime)}.</li>
 *   <li><b>Démarrage programmé</b> : quand l'instant programmé est atteint,
 *       l'appareil devient actif, et l'instant programmé et l'heure limite sont
 *       effacés (déclenchement unique). Le cycle suivant devra fournir sa propre heure
 *       limite.</li>
 *   <li><b>Décalage selon le prix</b> : l'appareil ne connaît pas les prix futurs.
 *       C'est le gestionnaire de la communauté qui propose un créneau ;
 *       {@link #decalerSelonPrix} l'accepte seulement si le prix courant dépasse le
 *       seuil et si le créneau respecte l'heure limite.</li>
 * </ul>
 * <b>Effet de bord :</b> le démarrage programmé est détecté par
 * {@link #demarrageProgramme}, appelée par les sous-classes lors de la consommation.
 * Tant qu'aucune consommation n'a été demandée après l'instant programmé,
 * {@link #estActif()} renvoie encore {@code false}.
 * <p>
 * <b>Attention :</b> {@link #reprogrammer(LocalDateTime)}, imposée par
 * {@link Pilotable}, ne vérifie pas l'heure limite ; seule {@link #decalerSelonPrix}
 * la vérifie.
 */
public abstract class ApplianceProgrammable extends SourceConsommation implements Pilotable {

    /** {@code true} si l'appareil est en fonctionnement. */
    private boolean actif;
    /** Instant de démarrage programmé, ou {@code null} si aucun. */
    private LocalDateTime instantProgramme;
    /** Heure de démarrage au plus tard du cycle en attente, ou {@code null} si aucune. */
    private LocalDateTime heureLimite;

    /**
     * Crée un appareil à l'arrêt, sans démarrage programmé.
     *
     * @param nom                nom de l'équipement
     * @param zone               zone réseau de rattachement
     * @param puissanceConsommee puissance électrique maximale (kW), strictement positive
     */
    protected ApplianceProgrammable(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);

    }

    /**
     * Indique si l'appareil est en fonctionnement.
     *
     * @return {@code true} si l'appareil est en fonctionnement
     */
    public boolean estActif() {
        return actif;
    }

    /**
     * Instant de démarrage programmé.
     *
     * @return instant de démarrage programmé, ou {@code null} si aucun
     */
    public LocalDateTime getInstantProgramme() {
        return instantProgramme;
    }

    /**
     * Heure de démarrage au plus tard du cycle en attente.
     *
     * @return heure limite de démarrage, ou {@code null} si aucun cycle n'est programmé
     */
    public LocalDateTime getHeureLimite() {
        return heureLimite;
    }

    /** Met l'appareil en fonctionnement immédiatement. */
    @Override
    public void activer() {
        actif = true;
    }

    /** Arrête l'appareil. */
    @Override
    public void desactiver() {
        actif = false;
    }

    /**
     * Fixe l'instant de démarrage programmé, sans vérifier l'heure limite.
     *
     * @param instant nouvel instant de démarrage
     * @throws IllegalArgumentException si {@code instant} vaut {@code null}
     */
    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null)
            throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }

    /**
     * Décale le démarrage vers le créneau proposé par le gestionnaire si le prix
     * courant dépasse le seuil et si le créneau ne dépasse pas l'heure limite. Sans
     * heure limite (aucun cycle programmé), l'appareil n'est jamais décalé.
     *
     * @param prixCourant    prix courant de l'énergie
     * @param seuilPrix      prix au-delà duquel un décalage est souhaitable
     * @param creneauPropose nouveau démarrage proposé ; {@code null} est refusé
     * @return {@code true} si l'appareil a été reporté, {@code false} sinon (rien
     *         n'est alors modifié)
     */
    public boolean decalerSelonPrix(
            double prixCourant,
            double seuilPrix,
            LocalDateTime creneauPropose) {
        if (heureLimite == null) {
            return false;
        }

        if (creneauPropose == null)
            return false;

        if (prixCourant > seuilPrix
                && !creneauPropose.isAfter(heureLimite)) {

            reprogrammer(creneauPropose);
            return true;
        }

        return false;
    }

    /**
     * Active l'appareil si l'instant programmé est atteint, puis efface l'instant
     * programmé et l'heure limite. À appeler par les sous-classes au début de
     * {@link #puissanceKwConso}.
     *
     * @param instant instant courant
     */
    protected void demarrageProgramme(LocalDateTime instant) {
        if (instantProgramme != null
                && !instant.isBefore(instantProgramme)) {

            actif = true;
            instantProgramme = null;
            heureLimite = null;
        }
    }

    /**
     * Lance un nouveau cycle : programme son démarrage et fixe l'heure de démarrage
     * au plus tard acceptée par l'utilisateur.
     *
     * @param debutSouhaite instant de démarrage souhaité
     * @param heureLimite   heure de démarrage au plus tard, pas avant
     *                      {@code debutSouhaite}
     * @throws IllegalArgumentException si un argument vaut {@code null} ou si
     *                                  l'heure limite précède le début souhaité
     */
    public void programmerCycle(
            LocalDateTime debutSouhaite,
            LocalDateTime heureLimite) {

        if (debutSouhaite == null || heureLimite == null) {
            throw new IllegalArgumentException(
                    "Les dates de début et de fin sont obligatoires");
        }

        if (heureLimite.isBefore(debutSouhaite)) {
            throw new IllegalArgumentException(
                    "L'heure limite ne peut pas être antérieure au début souhaité");
        }

        reprogrammer(debutSouhaite);
        this.heureLimite = heureLimite;
    }
}
