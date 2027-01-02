package marche;

/**
 * Un vendeur et un acheteur qui pourraient faire un échange.
 *
 * @param vente offre de vente
 * @param achat demande d'achat
 */
public record Paire(Offre vente, Offre achat) {

    /** {@return la distance entre les deux membres, en km} */
    public double distance() {
        return vente.getMembreEmetteur().getPosition()
                .calculerDistance(achat.getMembreEmetteur().getPosition());
    }
}
