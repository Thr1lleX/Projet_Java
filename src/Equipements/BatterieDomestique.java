package Equipements;

import Reseau.ZoneReseau;

public class BatterieDomestique extends Stockage {

    public BatterieDomestique(String nom, ZoneReseau zone, double capacite, double tauxDegradation) {
        super(nom, zone, capacite, tauxDegradation);
    }
}
