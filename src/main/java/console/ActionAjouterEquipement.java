package console;

import equipements.Equipement;
import interfaces.Pilotable;
import membres.MembreCommunaute;

/**
 * Ajoute un équipement à un membre. Les appareils pilotables sont créés éteints, alors on
 * demande s'il faut les allumer, sinon ils ne font rien pendant la simulation.
 */
public final class ActionAjouterEquipement implements ActionMenu {

    @Override
    public String libelle() {
        return "Ajouter un équipement à un membre";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        MembreCommunaute membre = Questions.membre(session, saisie);
        TypeEquipement type = TypeEquipement.demander(saisie);
        String nom = saisie.lireTexte("Nom de l'équipement", type.libelle());
        Equipement equipement = type.creer(nom, session.getGestionnaire().getZoneReseau(), saisie);

        if (equipement instanceof Pilotable pilotable) {
            boolean allumer = Questions.ouiNon(saisie, "Mettre en marche (ou brancher) maintenant ?");
            if (allumer) {
                pilotable.activer();
            }
        }
        membre.ajouterEquipement(equipement);
        saisie.afficher("Ajouté à " + session.getNom(membre) + " : " + nom + ".");
    }
}
