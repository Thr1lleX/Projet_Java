package Exceptions;

/**
 * Levée lorsqu'une opération ferait passer le solde d'un membre sous son seuil de découvert
 * autorisé (voir {@code MembreCommunaute#mettreAJourSolde(double)}).
 */
public class SoldeInsuffisantException extends EnergieException {

    private final double solde;
    private final double montant;
    private final double seuilDecouvert;

    /**
     * @param solde          solde courant du membre
     * @param montant        variation demandée (négative pour un débit)
     * @param seuilDecouvert plancher autorisé pour le solde
     */
    public SoldeInsuffisantException(double solde, double montant, double seuilDecouvert) {
        super("Solde insuffisant : solde=" + solde + ", opération=" + montant
                + ", seuil de découvert=" + seuilDecouvert);
        this.solde = solde;
        this.montant = montant;
        this.seuilDecouvert = seuilDecouvert;
    }

    public double getSolde() { return solde; }
    public double getMontant() { return montant; }
    public double getSeuilDecouvert() { return seuilDecouvert; }
}