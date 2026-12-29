
package simulation;

import membres.MembreCommunaute;
import equipements.Batterie;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import interfaces.Consommateur;
import interfaces.Producteur;

import java.util.LinkedHashMap;
import java.util.Map;

public class GestionnaireCommunaute {

    private final List<MembreCommunaute> membres = new ArrayList<>();
    private final List<Batterie> batteriesCommunautaires = new ArrayList<>();
    private final List<ResultatMarcheHoraire> histResultats = new ArrayList<>();

    private final ZoneReseau zoneReseau;
    private final EtapeMarche etapeMarche;
    private final PasDeTemps pas;
    private LocalDateTime instantCourant;

    private final List<BilanHoraire> histBilans = new ArrayList<>();

    public GestionnaireCommunaute(
            ZoneReseau zoneReseau,
            EtapeMarche etapeMarche,
            PasDeTemps pas,
            LocalDateTime instantDebut) {

        if (zoneReseau == null)
            throw new IllegalArgumentException("Zone réseau obligatoire");
        if (etapeMarche == null)
            throw new IllegalArgumentException("Étape de marché obligatoire");
        if (pas == null)
            throw new IllegalArgumentException("Pas de temps obligatoire");
        if (instantDebut == null)
            throw new IllegalArgumentException("Instant de début obligatoire");

        this.zoneReseau = zoneReseau;
        this.etapeMarche = etapeMarche;
        this.pas = pas;
        this.instantCourant = instantDebut;
    }

    public void ajouterMembre(MembreCommunaute membre) {
        if (membre == null) {
            throw new IllegalArgumentException("Membre obligatoire");
        }
        if (membres.contains(membre)) {
            throw new IllegalArgumentException("Membre déjà présent");
        }
        membres.add(membre);
    }

    public void ajouterBatterieCommunautaire(Batterie batterie) {
        if (batterie == null) {
            throw new IllegalArgumentException("Batterie obligatoire");
        }
        if (batteriesCommunautaires.contains(batterie)) {
            throw new IllegalArgumentException("Batterie déjà présente");
        }
        batteriesCommunautaires.add(batterie);
    }

    public List<MembreCommunaute> getMembres() {
        return Collections.unmodifiableList(membres);
    }

    public List<Batterie> getBatteriesCommunautaires() {
        return Collections.unmodifiableList(batteriesCommunautaires);
    }

    public List<ResultatMarcheHoraire> getHistResultats() {
        return Collections.unmodifiableList(histResultats);
    }

    public ZoneReseau getZoneReseau() {
        return zoneReseau;
    }

    public EtapeMarche getEtapeMarche() {
        return etapeMarche;
    }

    public PasDeTemps getPas() {
        return pas;
    }

    public LocalDateTime getInstantCourant() {
        return instantCourant;
    }

    public List<BilanHoraire> getHistBilans() {
        return Collections.unmodifiableList(histBilans);
    }

    /**
     * Simule un nombre d'heures correspondant à la durée du pas de temps.
     */
    public void simuler() {
        long nombreHeures = pas.getDuree().toHours();

        for (long i = 0; i < nombreHeures; i++) {
            simulerHeure();
        }
    }

    private double calculerProduction(MembreCommunaute membre) {
        double production = 0.0;
        for (Producteur producteur : membre.getEquipementsParType(Producteur.class)) {
            production += producteur.produireEnergie(instantCourant);

        }
        return production;
    }

    private double calculerConsommation(MembreCommunaute membre) {
        double consommation = 0.0;
        // Consommation : un seul appel par équipement.
        for (Consommateur consommateur : membre.getEquipementsParType(Consommateur.class)) {
            consommation += consommateur.consommerEnergie(instantCourant);
        }

        return consommation;

    }

    /**
     * Simule une heure complète : production, consommation et marché.
     */
    private void simulerHeure() {

        Map<MembreCommunaute, BilanMembre> bilans = new LinkedHashMap<>();

        for (MembreCommunaute membre : membres) {
            double consommation = calculerConsommation(membre);
            double production = calculerProduction(membre);

            // Historique du membre : consommation en premier.
            membre.ajouterHistorique(instantCourant, consommation, production);

            // Bilan énergétique individuel, sans stockage ni V2G.
            double bilanRestant = production - consommation;

            bilans.put(membre, new BilanMembre(
                    production,
                    consommation,
                    0.0,
                    0.0,
                    bilanRestant));
        }

        // Construction du bilan communautaire.
        BilanHoraire bilan = new BilanHoraire(
                instantCourant,
                bilans,
                0.0,
                0.0);

        // Exécution du marché.
        ResultatMarcheHoraire resultat = etapeMarche.executer(bilan, zoneReseau);

        // Enregistrement des historiques.
        histBilans.add(bilan);
        histResultats.add(resultat);

        // Avancement de l'horloge en dernier.
        instantCourant = instantCourant.plusHours(1);
    }
}
