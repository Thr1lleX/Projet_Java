package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class ChauffeEau extends ApplianceProgrammable {

    public ChauffeEau(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone, puissanceConsommee);
    }
    @Override
    public double consommerEnergie(LocalDateTime instant) {
        // TODO : consommation liée au cycle de chauffe
        throw new UnsupportedOperationException("TODO");
    }
}