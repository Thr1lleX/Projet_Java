package marche;

import membres.MembreCommunaute;

import java.util.Comparator;
import java.util.List;

/**
 * Sert d'abord les membres qui ont le moins échangé depuis le début de la simulation. Un membre
 * qui n'a rien eu à une heure passe donc devant les autres à l'heure suivante.
 * <p>
 * Le classement est fait une fois par heure, il ne bouge pas pendant les échanges de l'heure.
 */
public class AppariementParEquite implements StrategieAppariement {

    @Override
    public void trier(List<Paire> paires, List<Transaction> historique) {
        // L'acheteur compte en premier, et le vendeur départage.
        paires.sort(Comparator
                .comparingDouble((Paire p) -> energieEchangee(p.achat().getMembreEmetteur(), historique))
                .thenComparingDouble(p -> energieEchangee(p.vente().getMembreEmetteur(), historique)));
    }

    /** Énergie déjà achetée ou vendue par ce membre, en kWh livrés. */
    private double energieEchangee(MembreCommunaute membre, List<Transaction> historique) {
        double total = 0;
        for (Transaction t : historique) {
            boolean concerne = t.getVendeur().equals(membre) || t.getAcheteur().equals(membre);
            if (concerne && t.getStatut() == StatutTransaction.EXECUTEE) {
                total += t.getQuantite();
            }
        }
        return total;
    }
}
