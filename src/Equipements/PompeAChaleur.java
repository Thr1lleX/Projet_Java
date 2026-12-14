package Equipements;

import Reseau.ZoneReseau;

import java.time.LocalDateTime;

public class PompeAChaleur extends ApplianceProgrammable {

    public PompeAChaleur(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);
    }

    @Override
    public double consommerEnergie(LocalDateTime instant) {
        // TODO : consommation dépendant de la température extérieure (getFacteursEnvironnementaux().getTemperature())
        throw new UnsupportedOperationException("TODO");
    }
}
