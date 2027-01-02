package console;

import contrats.Contrat;
import equipements.Equipement;
import equipements.Stockage;
import interfaces.Pilotable;
import marche.Offre;
import membres.MembreCommunaute;

import java.time.LocalDate;

/** Affiche chaque membre avec son solde, son contrat, ses équipements et ses offres en attente. */
public final class ActionConsulterMembres implements ActionMenu {

    @Override
    public String libelle() {
        return "Consulter les membres et leurs soldes";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        LocalDate jour = session.getGestionnaire().getInstantCourant().toLocalDate();
        if (session.getGestionnaire().getMembres().isEmpty()) {
            saisie.afficher("Aucun membre.");
        }
        for (MembreCommunaute membre : session.getGestionnaire().getMembres()) {
            Contrat contrat = membre.getContrat();
            saisie.afficher(session.getNom(membre) + " : solde " + Affichage.euros(membre.getSolde())
                    + ", contrat du " + contrat.getDateDebut() + " au " + contrat.getDateFin()
                    + validite(contrat, jour));
            for (Equipement equipement : membre.getEquipements()) {
                saisie.afficher("  - " + decrire(equipement));
            }
            for (Offre offre : membre.getOffresActives()) {
                saisie.afficher("  Offre en attente : " + Affichage.sens(offre.getType()) + " de "
                        + Affichage.energie(offre.getQuantite()) + " à " + Affichage.prix(offre.getPrixLimite()));
            }
        }
        for (Equipement batterie : session.getGestionnaire().getBatteriesCommunautaires()) {
            saisie.afficher("Commun : " + decrire(batterie));
        }
    }

    /** Texte à ajouter après les dates si le contrat n'est pas valide ce jour-là. */
    private static String validite(Contrat contrat, LocalDate jour) {
        if (contrat.estExpire(jour)) {
            return " (EXPIRÉ)";
        }
        if (jour.isBefore(contrat.getDateDebut())) {
            return " (pas encore commencé)";
        }
        return "";
    }

    private static String decrire(Equipement equipement) {
        // La voiture est aussi un Stockage, donc il faut tester Pilotable avant.
        if (equipement instanceof Pilotable pilotable) {
            return equipement.getNom() + " : " + ActionPiloterAppareil.etat(pilotable);
        }
        if (equipement instanceof Stockage stockage) {
            return equipement.getNom() + " : charge " + Affichage.energie(stockage.getEtatCharge())
                    + " sur " + Affichage.energie(stockage.getCapaciteEffective());
        }
        return equipement.getNom();
    }
}
