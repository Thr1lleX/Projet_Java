package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class LaveLinge extends ApplianceProgrammable {

    public LaveLinge(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);
    }

    @Override
    public double consommerEnergie(LocalDateTime instant) {
        // TODO : consommation liée au cycle de lavage
        throw new UnsupportedOperationException("TODO");
    }
}
