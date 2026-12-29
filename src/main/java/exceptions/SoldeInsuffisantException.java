package exceptions;

/**
 * Levée lorsqu'une opération ferait passer le solde d'un membre sous son seuil de découvert
 * autorisé (voir {@code MembreCommunaute#mettreAJourSolde(double)}).
 */
public class SoldeInsuffisantException extends EnergieException {

    /** Solde au moment de l'opération, en euros. */
    private final double solde;
    /** Variation demandée, en euros ; négative pour un débit. */
    private final double montant;
    /** Plancher autorisé pour le solde, en euros. */
    private final double seuilDecouvert;

    /**
     * Crée l'exception.
     *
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

    /** {@return le solde au moment de l'opération, en euros} */
    public double getSolde() { return solde; }

    /** {@return la variation demandée, en euros} */
    public double getMontant() { return montant; }

    /** {@return le plancher autorisé pour le solde, en euros} */
    public double getSeuilDecouvert() { return seuilDecouvert; }
}