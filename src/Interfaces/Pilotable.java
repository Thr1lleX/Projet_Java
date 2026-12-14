package Interfaces;

import java.time.LocalDateTime;

/** Capacité à être piloté à distance (activation, report). */
public interface Pilotable {
    void activer();
    void desactiver();
    void reprogrammer(LocalDateTime instant);
}