package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class Hydrolienne extends SourceProduction {

    public Hydrolienne(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone, puissanceNominale);
    }

    @Override
    public double produireEnergie(LocalDateTime instant) {
        // TODO : modèle de courant/marée (absent de ConditionsEnvironnementales : à ajouter ou à simuler)
        throw new UnsupportedOperationException("TODO");
    }
}