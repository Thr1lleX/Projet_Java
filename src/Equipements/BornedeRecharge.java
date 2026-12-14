package Equipements;

import Interfaces.Pilotable;
import Reseau.ZoneReseau;

import java.time.LocalDateTime;

public class BornedeRecharge extends SourceConsommation implements Pilotable {

    private boolean actif;
    private LocalDateTime instantProgramme;

    public BornedeRecharge(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);
    }

    public boolean estActif() { return actif; }
    public LocalDateTime getInstantProgramme() { return instantProgramme; }

    @Override
    public double consommerEnergie(LocalDateTime instant) {
        // TODO : consommation seulement si active et un véhicule est branché
        throw new UnsupportedOperationException("TODO");
    }

    @Override public void activer() { actif = true; }
    @Override public void desactiver() { actif = false; }

    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }
}
