package Equipements;

import Interfaces.Stockable;
import Reseau.ZoneReseau;

/** Équipement de stockage avec dégradation par cycles. */
public abstract class Stockage extends Equipement implements Stockable {

    private final double capacite;        // kWh
    private double etatCharge;            // kWh, dans [0 ; capacite]
    private int nbCycles;
    private final double tauxDegradation; // perte de capacité par cycle, dans [0 ; 1]

    protected Stockage(String nom, ZoneReseau zone, double capacite, double tauxDegradation) {
        super(nom, zone);
        if (capacite <= 0) throw new IllegalArgumentException("Capacité > 0 requise");
        if (tauxDegradation < 0 || tauxDegradation > 1) throw new IllegalArgumentException("Taux dans [0 ; 1]");
        this.capacite = capacite;
        this.tauxDegradation = tauxDegradation;
    }

    public double getCapacite() { return capacite; }
    public double getEtatCharge() { return etatCharge; }
    public int getNbCycles() { return nbCycles; }
    public double getTauxDegradation() { return tauxDegradation; }

    /** Capacité utile après dégradation. */
    public double getCapaciteEffective() {
        return capacite * Math.max(0.0, 1.0 - tauxDegradation * nbCycles); // TODO : valider le modèle
    }

    protected void setEtatCharge(double etatCharge) {
        if (etatCharge < 0 || etatCharge > getCapaciteEffective()) {
            throw new IllegalArgumentException("État de charge hors limites");
        }
        this.etatCharge = etatCharge;
    }

    protected void incrementerCycles() { nbCycles++; }

    @Override
    public double stocker(double qte) {
        // TODO : plafonner à la capacité effective, mettre à jour etatCharge et nbCycles
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public double destocker(double qte) {
        // TODO : plafonner à etatCharge, mettre à jour etatCharge
        throw new UnsupportedOperationException("TODO");
    }

    @Override
    public double niveauStock() { return etatCharge; }
}
