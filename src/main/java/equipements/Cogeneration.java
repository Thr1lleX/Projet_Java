package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class Cogeneration extends SourceProduction {

    public Cogeneration(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone, puissanceNominale);
    }

    @Override
    public double produireEnergie(LocalDateTime instant) {
        // TODO : production pilotée (indépendante de la météo), ex. puissance nominale x durée du pas
        throw new UnsupportedOperationException("TODO");
    }
}
