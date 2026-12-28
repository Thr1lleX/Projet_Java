package simulation;

import exceptions.ContratInvalideException;
import membres.MembreCommunaute;

import java.time.LocalDateTime;

/** Fournit le prix limite en €/kWh à appliquer aux offres d'un membre. */
@FunctionalInterface
public interface PolitiquePrixLimite {

    /**
     * Calcule le prix limite applicable au membre à l'instant indiqué.
     * @throws ContratInvalideException si le contrat du membre n'est plus valide
     */
    double calculerPrixLimite(MembreCommunaute membre, LocalDateTime instant)
            throws ContratInvalideException;
}
