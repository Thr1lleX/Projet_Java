package console;

import contrats.Contrat;
import membres.MembreCommunaute;
import reseau.Position;

import java.time.LocalDate;

/** Ajoute un membre et son contrat à la simulation en cours. */
public final class ActionAjouterMembre implements ActionMenu {

    /** Limite des coordonnées (km). */
    private static final double DISTANCE_MAX = 1000;

    @Override
    public String libelle() {
        return "Ajouter un membre et son contrat";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        String nom = lireNomLibre(session, saisie);
        TypeMembre typeMembre = TypeMembre.demander(saisie);
        double x = saisie.lireNombre("Position est-ouest (km)", -DISTANCE_MAX, DISTANCE_MAX, 0);
        double y = saisie.lireNombre("Position nord-sud (km)", -DISTANCE_MAX, DISTANCE_MAX, 0);
        Position position = new Position(x, y);
        double solde = saisie.lireNombre("Solde de départ (€)", typeMembre.seuilDecouvert(), 1e6, 20);

        LocalDate aujourdhui = session.getGestionnaire().getInstantCourant().toLocalDate();
        TypeContrat typeContrat = TypeContrat.demander(saisie);
        Contrat contrat = typeContrat.creer(saisie, aujourdhui);

        MembreCommunaute membre = typeMembre.creer(saisie, position, contrat, solde);
        session.ajouterMembre(nom, membre);
        saisie.afficher(nom + " a rejoint la communauté, sans équipement pour l'instant.");
    }

    /** Redemande le nom tant qu'il est déjà pris. */
    private static String lireNomLibre(Session session, Saisie saisie) {
        String nom = saisie.lireTexte("Nom du membre :");
        while (nomDejaPris(session, nom)) {
            saisie.afficher("Erreur : ce nom est déjà utilisé.");
            nom = saisie.lireTexte("Nom du membre :");
        }
        return nom;
    }

    private static boolean nomDejaPris(Session session, String nom) {
        for (MembreCommunaute membre : session.getGestionnaire().getMembres()) {
            if (session.getNom(membre).equals(nom)) {
                return true;
            }
        }
        return false;
    }
}
