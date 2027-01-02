package equipements;

import interfaces.Pilotable;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Unité de cogénération : elle brûle un combustible (gaz, biomasse…) dans un moteur
 * ou une turbine et produit en même temps de l'électricité et de la chaleur. Seule
 * la production électrique est modélisée ici.
 * <p>
 * Sa production ne dépend pas de la météo : elle est <b>pilotable</b>.
 * <ul>
 *   <li>active : elle produit sa puissance nominale ;</li>
 *   <li>inactive : elle ne brûle plus de combustible et ne produit rien.</li>
 * </ul>
 * Elle est inactive à sa création. Un démarrage peut être programmé avec
 * {@link #reprogrammer(LocalDateTime)} : il se déclenche une seule fois, au premier
 * calcul de production à un instant égal ou postérieur à l'instant programmé.
 * <p>
 * <b>Effet de bord :</b> ce déclenchement a lieu dans {@link #puissanceKw}. Tant
 * qu'aucune production n'a été calculée après l'instant programmé,
 * {@link #estActif()} renvoie encore {@code false}.
 */
public class Cogeneration extends SourceProduction implements Pilotable {

    /** {@code true} si l'unité est en marche. */
    private boolean actif = false;

    /** Instant de démarrage programmé, ou {@code null} si aucun démarrage n'est programmé. */
    private LocalDateTime instantProgramme;

    /**
     * Crée une unité de cogénération, inactive et sans démarrage programmé.
     *
     * @param nom               nom de l'équipement (non vide)
     * @param zone              zone réseau de rattachement (non nulle)
     * @param puissanceNominale puissance électrique nominale en kW, strictement positive
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public Cogeneration(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone, puissanceNominale);
    }

    /**
     * Renvoie {@code true} si l'unité est en marche.
     *
     * @return {@code true} si l'unité est en marche
     */
    public boolean estActif() {
        return actif;
    }

    /**
     * Renvoie l'instant de démarrage programmé, ou {@code null} s'il n'y en a pas.
     *
     * @return l'instant de démarrage programmé, ou {@code null} s'il n'y en a pas
     */
    public LocalDateTime getInstantProgramme() {
        return instantProgramme;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Déclenche d'abord le démarrage programmé si {@code instant} l'a atteint
     * (puis l'efface), et renvoie la puissance nominale si l'unité est active, 0 sinon.
     */
    @Override
    protected double puissanceKw(LocalDateTime instant) {
        if (instantProgramme != null && !instant.isBefore(instantProgramme)) {
            actif = true;
            instantProgramme = null;
        }

        return actif ? getPuissanceNominale() : 0;
    }

    /** Met l'unité en marche immédiatement. */
    @Override
    public void activer() {
        actif = true;
    }

    /** Arrête l'unité immédiatement. Un démarrage déjà programmé reste programmé. */
    @Override
    public void desactiver() {
        actif = false;
    }

    /**
     * Programme un démarrage de l'unité. Il se déclenchera une seule fois, au premier
     * calcul de production à un instant égal ou postérieur à {@code instant}. Une
     * nouvelle programmation remplace la précédente.
     *
     * @param instant instant de démarrage souhaité
     * @throws IllegalArgumentException si {@code instant} est nul
     */
    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null)
            throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }
}
