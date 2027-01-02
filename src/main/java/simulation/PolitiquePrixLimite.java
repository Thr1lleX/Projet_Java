package simulation;

import exceptions.ContratInvalideException;
import membres.MembreCommunaute;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Fournit le prix limite en €/kWh à appliquer aux offres d'un membre. */
@FunctionalInterface
public interface PolitiquePrixLimite extends Serializable {

    /**
     * Calcule le prix limite applicable au membre à l'instant indiqué.
     *
     * @param membre  membre qui émet l'offre
     * @param instant instant simulé
     * @return prix limite, en €/kWh
     * @throws ContratInvalideException si le contrat du membre n'est pas valide
     */
    double calculerPrixLimite(MembreCommunaute membre, LocalDateTime instant)
            throws ContratInvalideException;
}
