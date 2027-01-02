package console;

import membres.MembreCommunaute;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Questions qui reviennent dans plusieurs actions. */
final class Questions {

    /** Au-delà, on propose de raccourcir l'affichage. */
    private static final int HEURES_RECENTES = 24;

    private Questions() {
    }

    /**
     * Affiche une liste numérotée et lit le choix.
     *
     * @return l'indice du choix dans la liste, à partir de 0
     */
    static int choisirIndice(Saisie saisie, String question, List<String> lignes) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < lignes.size(); i++) {
            indices.add(i);
        }
        // Saisie.choisir veut savoir quel texte afficher pour chaque indice.
        return saisie.choisir(question, indices, i -> lignes.get(i));
    }

    /**
     * Demande de choisir un membre.
     *
     * @throws IllegalArgumentException s'il n'y a aucun membre
     */
    static MembreCommunaute membre(Session session, Saisie saisie) {
        List<MembreCommunaute> membres = session.getGestionnaire().getMembres();
        if (membres.isEmpty()) {
            throw new IllegalArgumentException("Aucun membre dans la communauté, ajoutez-en un d'abord");
        }
        List<String> noms = new ArrayList<>();
        for (MembreCommunaute membre : membres) {
            noms.add(session.getNom(membre));
        }
        int indice = choisirIndice(saisie, "Membre :", noms);
        return membres.get(indice);
    }

    static boolean ouiNon(Saisie saisie, String question) {
        int indice = choisirIndice(saisie, question, List.of("Oui", "Non"));
        return indice == 0;
    }

    /**
     * Demande une date et une heure, qui ne doivent pas être avant le minimum.
     *
     * @param minimum premier instant accepté, sa date est proposée par défaut
     */
    static LocalDateTime instant(Saisie saisie, String question, LocalDateTime minimum) {
        while (true) {
            LocalDate date = saisie.lireDate(question + " - date (AAAA-MM-JJ)", minimum.toLocalDate());
            int heure = saisie.lireEntier(question + " - heure (0 à 23)", 0, 23);
            LocalDateTime instant = date.atTime(heure, 0);
            if (!instant.isBefore(minimum)) {
                return instant;
            }
            saisie.afficher("Erreur : au plus tôt " + Affichage.instant(minimum) + ".");
        }
    }

    /**
     * Si l'historique est long, demande s'il faut se limiter aux 24 dernières heures.
     *
     * @param taille nombre d'heures dans l'historique
     * @return l'indice à partir duquel afficher
     */
    static int premiereHeure(Saisie saisie, int taille) {
        if (taille > HEURES_RECENTES
                && ouiNon(saisie, "Limiter aux " + HEURES_RECENTES + " dernières heures ?")) {
            return taille - HEURES_RECENTES;
        }
        return 0;
    }
}
