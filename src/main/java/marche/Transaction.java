package marche;

import membres.MembreCommunaute;
import java.time.LocalDateTime;

/** Échange d'énergie entre un vendeur et un acheteur. */
public class Transaction {

    private final LocalDateTime horodatage;
    private final double quantite;       // kWh livrés à l'acheteur
    private final double prix;           // €/kWh
    private final MembreCommunaute vendeur;
    private final MembreCommunaute acheteur;
    private StatutTransaction statut;

    public Transaction(LocalDateTime horodatage, double quantite, double prix,
                       MembreCommunaute vendeur, MembreCommunaute acheteur) {
        if (horodatage == null || vendeur == null || acheteur == null) {
            throw new IllegalArgumentException("Horodatage, vendeur et acheteur obligatoires");
        }
        if (quantite <= 0 || prix < 0) {
            throw new IllegalArgumentException("Quantité > 0 et prix >= 0 requis");
        }
        if (vendeur.equals(acheteur)) {
            throw new IllegalArgumentException("Vendeur et acheteur doivent être différents");
        }
        this.horodatage = horodatage;
        this.quantite = quantite;
        this.prix = prix;
        this.vendeur = vendeur;
        this.acheteur = acheteur;
        this.statut = StatutTransaction.PROPOSEE;
    }

    public LocalDateTime getHorodatage() { return horodatage; }
    public double getQuantite() { return quantite; }
    public double getPrix() { return prix; }
    public MembreCommunaute getVendeur() { return vendeur; }
    public MembreCommunaute getAcheteur() { return acheteur; }
    public StatutTransaction getStatut() { return statut; }

    /** @return montant total (quantité x prix unitaire) */
    public double getMontant() { return quantite * prix; }

    /**
     * Change le statut en respectant les transitions autorisées :
     * PROPOSEE -> ACCEPTEE | ANNULEE | REJETEE_RESEAU ; ACCEPTEE -> EXECUTEE | ANNULEE.
     * @throws IllegalStateException si la transition est interdite
     */
    public void setStatut(StatutTransaction nouveau) {
        boolean ok = switch (statut) {
            case PROPOSEE -> nouveau == StatutTransaction.ACCEPTEE
                    || nouveau == StatutTransaction.ANNULEE
                    || nouveau == StatutTransaction.REJETEE_RESEAU;
            case ACCEPTEE -> nouveau == StatutTransaction.EXECUTEE
                    || nouveau == StatutTransaction.ANNULEE;
            default -> false;
        };
        if (!ok) throw new IllegalStateException("Transition interdite : " + statut + " -> " + nouveau);
        this.statut = nouveau;
    }
}
