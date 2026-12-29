package interfaces;

import java.time.LocalDateTime;

/** Capacité à consommer de l'énergie. */
public interface Consommateur {
    /**
     * Consomme de l'énergie pendant une heure et fait évoluer l'état de l'appareil.
     *
     * @param instant début de l'heure considérée
     * @return énergie consommée, en kWh
     */
    double consommerEnergie(LocalDateTime instant);

    /** {@return besoin d'énergie courant (kWh)} */
    double besoinEnergie();
}