package reseau;

import java.time.LocalDateTime;

/** Fait évoluer la météo d'une zone au fil de la simulation. */
@FunctionalInterface
public interface ProfilMeteo {
    /**
     * Met à jour les conditions pour l'instant donné.
     *
     * @param instant    instant de simulation courant
     * @param conditions conditions de la zone, modifiées sur place
     */
    void appliquer(LocalDateTime instant, ConditionsEnvironnementales conditions);
}
