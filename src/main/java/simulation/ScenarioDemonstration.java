package simulation;

import contrats.ContratCommunautaire;
import contrats.ContratVariable;
import equipements.Batterie;
import equipements.ChauffeEau;
import equipements.Eolienne;
import equipements.LaveLinge;
import equipements.PanneauSolaire;
import equipements.PompeAChaleur;
import equipements.VehiculeElectriqueV2G;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import membres.ProsommateurProfessionnel;
import membres.ProsommateurResidentiel;
import reseau.ConditionsEnvironnementales;
import reseau.MeteoJournaliere;
import reseau.Position;
import reseau.ZoneReseau;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Communauté d'exemple de trois membres, prête à simuler une journée d'été.
 * <ul>
 *   <li><b>Maison solaire</b> : panneaux, batterie domestique et chauffe-eau. Vend son
 *       surplus en journée.</li>
 *   <li><b>Famille</b> : voiture V2G, lave-linge et chauffe-eau. La voiture part à 8 h et
 *       revient à 18 h ; le lave-linge, prévu à 19 h, peut attendre 23 h.</li>
 *   <li><b>Atelier</b> : petite éolienne, chauffe-eau et pompe à chaleur. Achète en
 *       journée.</li>
 * </ul>
 * Une batterie communautaire complète l'ensemble. Le marché applique un prix fixe, compris
 * entre le tarif du vendeur et celui des acheteurs.
 * <p>
 * <b>Approximation :</b> l'énergie dépensée par la voiture pendant son trajet n'est pas
 * modélisée ; elle revient avec la charge qu'elle avait au départ.
 */
public final class ScenarioDemonstration implements Serializable {

    /** Première heure simulée : minuit, un jour de juin. */
    public static final LocalDateTime DEBUT = LocalDateTime.of(2026, 6, 15, 0, 0);

    /** Heure de départ de la voiture. */
    private static final int HEURE_DEPART = 8;
    /** Heure de retour de la voiture, à laquelle elle est rebranchée. */
    private static final int HEURE_RETOUR = 18;
    /** Prix des échanges dans la communauté, en €/kWh. */
    private static final double PRIX_COMMUNAUTAIRE = 0.18;

    /** Zone réseau partagée par les trois membres. */
    private final ZoneReseau zone = new ZoneReseau(15, 0.02, new ConditionsEnvironnementales(0, 0, 15));
    /** Voiture de la famille. */
    private final VehiculeElectriqueV2G voiture = new VehiculeElectriqueV2G("Voiture", zone, 40, 0.0001, 7, 0.9, 15);
    /** Membre qui vend son surplus solaire. */
    private final MembreCommunaute maisonSolaire = creerMaisonSolaire();
    /** Membre qui possède la voiture et le lave-linge. */
    private final MembreCommunaute famille = creerFamille();
    /** Membre professionnel, acheteur en journée. */
    private final MembreCommunaute atelier = creerAtelier();
    /** Gestionnaire qui fait avancer la simulation, heure par heure. */
    private final GestionnaireCommunaute gestionnaire;

    /** Construit la communauté, à l'instant {@link #DEBUT}. */
    public ScenarioDemonstration() {
        EtapeMarche etapeMarche = new EtapeMarche(
                new MarcheEnergie(new PrixFixeCommunautaire(PRIX_COMMUNAUTAIRE)));
        gestionnaire = new GestionnaireCommunaute(zone, etapeMarche, PasDeTemps.HEURE, DEBUT,
                new MeteoJournaliere(900, 6, 19, 6));
        gestionnaire.ajouterMembre(maisonSolaire);
        gestionnaire.ajouterMembre(famille);
        gestionnaire.ajouterMembre(atelier);
        gestionnaire.ajouterBatterieCommunautaire(
                new Batterie("Batterie du quartier", zone, 10, 0.0001, 3, 0.95));
    }

    /**
     * Simule la prochaine heure. Rebranche d'abord la voiture si c'est l'heure de son
     * retour, et programme son prochain départ.
     */
    public void simulerHeure() {
        LocalDateTime instant = gestionnaire.getInstantCourant();
        if (instant.getHour() == HEURE_RETOUR) {
            voiture.activer();
            voiture.reprogrammer(instant.toLocalDate().plusDays(1).atTime(HEURE_DEPART, 0));
        }
        gestionnaire.simuler();
    }

    /** Simule 24 heures. */
    public void simulerJournee() {
        for (int heure = 0; heure < 24; heure++) {
            simulerHeure();
        }
    }

    /** {@return le gestionnaire de la communauté, pour lire les bilans et les transactions} */
    public GestionnaireCommunaute getGestionnaire() {
        return gestionnaire;
    }

    /** {@return la maison solaire} */
    public MembreCommunaute getMaisonSolaire() {
        return maisonSolaire;
    }

    /** {@return la famille} */
    public MembreCommunaute getFamille() {
        return famille;
    }

    /** {@return l'atelier} */
    public MembreCommunaute getAtelier() {
        return atelier;
    }

    /** {@return la voiture de la famille} */
    public VehiculeElectriqueV2G getVoiture() {
        return voiture;
    }

    /** Crée la maison solaire, batterie vide. */
    private MembreCommunaute creerMaisonSolaire() {
        MembreCommunaute membre = new ProsommateurResidentiel(new Position(0, 0),
                new ContratCommunautaire(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.15), 20, 3);
        membre.ajouterEquipement(new PanneauSolaire("Panneaux", zone, 9, 45, 0.2));
        membre.ajouterEquipement(new Batterie("Batterie domestique", zone, 10, 0.0001, 3, 0.95));
        membre.ajouterEquipement(chauffeEau(200, 8));
        return membre;
    }

    /** Crée la famille, avec une voiture branchée et chargée au-dessus de sa réserve. */
    private MembreCommunaute creerFamille() {
        MembreCommunaute membre = new ProsommateurResidentiel(new Position(0.5, 0), contratVariable(), 20, 4);
        for (int heure = 0; heure < 4; heure++) {
            voiture.stocker(voiture.getPuissanceMax());
        }
        voiture.activer();
        voiture.reprogrammer(DEBUT.withHour(HEURE_DEPART));
        membre.ajouterEquipement(voiture);

        LaveLinge laveLinge = new LaveLinge("Lave-linge", zone, 2, 1);
        laveLinge.programmerCycle(DEBUT.withHour(19), DEBUT.withHour(23));
        membre.ajouterEquipement(laveLinge);
        membre.ajouterEquipement(chauffeEau(250, 12));
        return membre;
    }

    /** Crée l'atelier. */
    private MembreCommunaute creerAtelier() {
        MembreCommunaute membre = new ProsommateurProfessionnel(new Position(0, 1), contratVariable(), 100, 10);
        membre.ajouterEquipement(new Eolienne("Éolienne", zone, 2, 3, 12, 25));
        membre.ajouterEquipement(chauffeEau(500, 40));
        PompeAChaleur pompe = new PompeAChaleur("Pompe à chaleur", zone, 3, 3.5, 0.1, 20, 7, 0.4);
        pompe.activer();
        membre.ajouterEquipement(pompe);
        return membre;
    }

    /** Contrat variable de 0,25 €/kWh : 0,20 la nuit, 0,325 à la pointe du soir. */
    private static ContratVariable contratVariable() {
        return new ContratVariable(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.25);
    }

    /** Crée un chauffe-eau en marche, du volume et du soutirage horaire donnés, en litres. */
    private ChauffeEau chauffeEau(double volume, double soutirage) {
        ChauffeEau chauffeEau = new ChauffeEau("Chauffe-eau", zone, 3, volume, 55, 15, soutirage, 0.01, 20);
        chauffeEau.activer();
        return chauffeEau;
    }
}
