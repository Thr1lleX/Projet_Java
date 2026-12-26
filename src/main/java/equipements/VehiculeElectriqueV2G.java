package equipements;

import interfaces.Consommateur;
import interfaces.Pilotable;
import interfaces.Producteur;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

/** Véhicule électrique : stocke, consomme (charge), produit (V2G) et se pilote. */
public class VehiculeElectriqueV2G extends Stockage implements Producteur, Consommateur, Pilotable {

    private boolean actif;
    private LocalDateTime instantProgramme;

    public VehiculeElectriqueV2G(String nom, ZoneReseau zone, double capacite, double tauxDegradation) {
        super(nom, zone, capacite, tauxDegradation);
    }

    // --- Producteur (décharge vers le réseau) ---
    @Override
    public double produireEnergie(LocalDateTime instant) {
        // TODO : restituer via destocker(), en conservant un niveau minimum pour l'usage du véhicule
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public double capaciteProduction() {
        // TODO : puissance de décharge maximale
        throw new UnsupportedOperationException("TODO");
    }

    // --- Consommateur (charge) ---
    @Override
    public double consommerEnergie(LocalDateTime instant) {
        // TODO : charger via stocker()
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public double besoinEnergie() {
        return getCapaciteEffective() - getEtatCharge();
    }

    // --- Pilotable ---
    @Override public void activer() { actif = true; }
    @Override public void desactiver() { actif = false; }

    @Override
    public void reprogrammer(LocalDateTime instant) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        this.instantProgramme = instant;
    }

    public boolean estActif() { return actif; }
    public LocalDateTime getInstantProgramme() { return instantProgramme; }
}
