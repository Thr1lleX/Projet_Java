package equipements;

import interfaces.Pilotable;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class BornedeRecharge extends Equipement implements Pilotable {

    private boolean actif;
    private LocalDateTime instantProgramme;
    private final double puissanceMax;

    public BornedeRecharge(String nom, ZoneReseau zone, double puissanceMax) {
        super(nom, zone);
        this.puissanceMax = puissanceMax;
    }

    public boolean estActif() {
        return actif;
    }

    public LocalDateTime getInstantProgramme() {
        return instantProgramme;
    }

    @Override
    public void activer() {
        actif = true;
    }

    @Override
    public void desactiver() {
        actif = false;
    }

    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null)
            throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }
}
