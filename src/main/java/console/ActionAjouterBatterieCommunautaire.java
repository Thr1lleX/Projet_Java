package console;

import equipements.Batterie;

/** Ajoute une batterie commune à toute la communauté. */
public final class ActionAjouterBatterieCommunautaire implements ActionMenu {

    @Override
    public String libelle() {
        return "Ajouter une batterie communautaire";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        String nom = saisie.lireTexte("Nom de la batterie", "Batterie du quartier");
        Batterie batterie = TypeEquipement.creerBatterie(nom,
                session.getGestionnaire().getZoneReseau(), saisie);
        session.getGestionnaire().ajouterBatterieCommunautaire(batterie);
        saisie.afficher(nom + " ajoutée, vide, au service de tous les membres.");
    }
}
