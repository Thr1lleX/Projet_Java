package console;

import marche.Offre;
import marche.StatutTransaction;
import marche.Transaction;
import simulation.BilanHoraire;
import simulation.BilanMembre;
import simulation.GestionnaireCommunaute;
import simulation.OffreRefusee;
import simulation.PasDeTemps;
import simulation.ResultatMarcheHoraire;

/** Avance d'une heure ou d'un jour, avec une ligne de résumé par heure. */
public final class ActionAvancer implements ActionMenu {

    /** Une heure ou un jour. */
    private final PasDeTemps pas;

    /**
     * Crée l'action.
     *
     * @param pas une heure ou un jour
     * @throws IllegalArgumentException si le pas est nul
     */
    public ActionAvancer(PasDeTemps pas) {
        if (pas == null) {
            throw new IllegalArgumentException("Pas de temps obligatoire");
        }
        this.pas = pas;
    }

    @Override
    public String libelle() {
        if (pas == PasDeTemps.HEURE) {
            return "Avancer d'une heure";
        }
        return "Avancer d'un jour";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        for (long heure = 0; heure < pas.getDuree().toHours(); heure++) {
            session.avancerUneHeure();
            resumer(session, saisie);
        }
    }

    /** Résume l'heure qu'on vient de simuler. */
    private void resumer(Session session, Saisie saisie) {
        GestionnaireCommunaute gestionnaire = session.getGestionnaire();
        BilanHoraire bilan = gestionnaire.getHistBilans().getLast();
        ResultatMarcheHoraire resultat = gestionnaire.getHistResultats().getLast();

        double production = 0;
        double consommation = 0;
        for (BilanMembre bilanMembre : bilan.getBilansParMembre().values()) {
            production += bilanMembre.production();
            consommation += bilanMembre.consommation();
        }
        double echange = 0;
        for (Transaction transaction : resultat.getTransactions()) {
            if (transaction.getStatut() == StatutTransaction.EXECUTEE) {
                echange += transaction.getQuantite();
            }
        }
        double manque = 0;
        for (double deficit : resultat.getDeficitsNonCouverts().values()) {
            manque += deficit;
        }

        saisie.afficher(Affichage.instant(bilan.getInstant())
                + " : production " + Affichage.energie(production)
                + ", consommation " + Affichage.energie(consommation)
                + ", échangé " + Affichage.energie(echange)
                + ", manque " + Affichage.energie(manque)
                + ", alertes : " + resultat.getAlertes().size());

        // Sur une journée entière ça ferait trop de lignes.
        if (pas == PasDeTemps.HEURE) {
            for (Transaction transaction : resultat.getTransactions()) {
                saisie.afficher("  " + ActionTransactions.decrire(session, transaction));
            }
        }
        for (OffreRefusee refus : resultat.getOffresRefusees()) {
            Offre offre = refus.offre();
            saisie.afficher("  Offre refusée : " + session.getNom(offre.getMembreEmetteur())
                    + ", " + Affichage.sens(offre.getType())
                    + " de " + Affichage.energie(offre.getQuantite())
                    + ", disponible " + Affichage.energie(refus.disponible()));
        }
    }
}
