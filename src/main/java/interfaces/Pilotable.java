package interfaces;

import java.time.LocalDateTime;

/** Capacité à être piloté à distance (activation, report). */
public interface Pilotable {
    /** Met l'équipement en marche, ou le branche. */
    void activer();

    /** Arrête l'équipement, ou le débranche. */
    void desactiver();

    /**
     * Fixe l'instant du prochain changement d'état programmé (démarrage ou départ).
     *
     * @param instant nouvel instant programmé
     */
    void reprogrammer(LocalDateTime instant);
}