package Equipements;

import Reseau.ZoneReseau;

public class BatterieCommunautaire extends Stockage {

    public BatterieCommunautaire(String nom, ZoneReseau zone, double capacite, double tauxDegradation) {
        super(nom, zone, capacite, tauxDegradation);
    }
}
