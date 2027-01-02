package console;

import equipements.ApplianceProgrammable;
import equipements.Cogeneration;
import equipements.Equipement;
import equipements.VehiculeElectriqueV2G;
import interfaces.Pilotable;
import membres.MembreCommunaute;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Allume, éteint ou programme un appareil. */
public final class ActionPiloterAppareil implements ActionMenu {

    @Override
    public String libelle() {
        return "Mettre en marche, arrêter ou programmer un appareil";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        List<Pilotable> appareils = new ArrayList<>();
        List<String> libelles = new ArrayList<>();
        for (MembreCommunaute membre : session.getGestionnaire().getMembres()) {
            for (Pilotable appareil : membre.getEquipementsParType(Pilotable.class)) {
                appareils.add(appareil);
                Equipement equipement = (Equipement) appareil;
                libelles.add(equipement.getNom() + " (" + session.getNom(membre) + ") : " + etat(appareil));
            }
        }
        if (appareils.isEmpty()) {
            throw new IllegalArgumentException("Aucun appareil pilotable dans la communauté");
        }

        int indice = Questions.choisirIndice(saisie, "Appareil :", libelles);
        Pilotable appareil = appareils.get(indice);

        int commande = Questions.choisirIndice(saisie, "Commande :", List.of(
                "Mettre en marche / brancher",
                "Arrêter / débrancher",
                "Programmer un démarrage, ou le départ d'un véhicule"));
        if (commande == 0) {
            appareil.activer();
        } else if (commande == 1) {
            appareil.desactiver();
        } else {
            programmer(appareil, session.getGestionnaire().getInstantCourant(), saisie);
        }
        saisie.afficher("Nouvel état : " + etat(appareil) + ".");
    }

    /**
     * Programme un appareil. Pour l'électroménager on demande aussi une heure limite, parce que
     * la simulation peut retarder le cycle si l'électricité est moins chère plus tard.
     */
    private static void programmer(Pilotable appareil, LocalDateTime courant, Saisie saisie) {
        if (appareil instanceof ApplianceProgrammable machine) {
            LocalDateTime debut = Questions.instant(saisie, "Démarrage souhaité", courant);
            LocalDateTime limite = Questions.instant(saisie, "Démarrage au plus tard", debut);
            machine.programmerCycle(debut, limite);
        } else if (appareil instanceof VehiculeElectriqueV2G) {
            appareil.reprogrammer(Questions.instant(saisie, "Départ", courant));
        } else {
            appareil.reprogrammer(Questions.instant(saisie, "Démarrage", courant));
        }
    }

    /** Décrit l'état d'un appareil pour l'affichage. */
    static String etat(Pilotable appareil) {
        if (appareil instanceof VehiculeElectriqueV2G voiture) {
            String texte = "débranché";
            if (voiture.estActif()) {
                texte = "branché";
            }
            texte += ", charge " + Affichage.energie(voiture.getEtatCharge());
            if (voiture.getInstantProgramme() != null) {
                texte += ", départ " + Affichage.instant(voiture.getInstantProgramme());
            }
            return texte;
        }

        if (appareil instanceof ApplianceProgrammable machine) {
            String texte = marcheOuArret(machine.estActif());
            if (machine.getInstantProgramme() != null) {
                texte += ", démarrage " + Affichage.instant(machine.getInstantProgramme());
            }
            if (machine.getHeureLimite() != null) {
                texte += " au plus tard " + Affichage.instant(machine.getHeureLimite());
            }
            return texte;
        }

        if (appareil instanceof Cogeneration groupe) {
            String texte = marcheOuArret(groupe.estActif());
            if (groupe.getInstantProgramme() != null) {
                texte += ", démarrage " + Affichage.instant(groupe.getInstantProgramme());
            }
            return texte;
        }
        return "état inconnu";
    }

    private static String marcheOuArret(boolean actif) {
        if (actif) {
            return "en marche";
        }
        return "à l'arrêt";
    }
}
