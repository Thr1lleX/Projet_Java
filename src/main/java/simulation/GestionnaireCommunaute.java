
package simulation;

import membres.MembreCommunaute;
import equipements.ApplianceProgrammable;
import equipements.Batterie;
import equipements.SourceConsommation;
import equipements.SourceProduction;
import equipements.VehiculeElectriqueV2G;
import reseau.ZoneReseau;
import exceptions.ContratInvalideException;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import interfaces.Consommateur;
import interfaces.Producteur;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import reseau.ProfilMeteo;

/**
 * Fait avancer la simulation de la communauté, heure par heure.
 * <p>
 * Déroulement d'une heure :
 * <ol>
 *   <li>mise à jour de la météo ;</li>
 *   <li>pour chaque membre : production, décalage des appareils programmables,
 *       consommation, puis voitures et batteries domestiques ;</li>
 *   <li>batteries communautaires, sur le solde global de la communauté ;</li>
 *   <li>marché, à partir de ce qui reste à chaque membre ;</li>
 *   <li>enregistrement des historiques et avancement de l'horloge.</li>
 * </ol>
 * Chaque équipement n'est sollicité qu'une fois par heure, car chaque appel fait
 * évoluer son état.
 */
public class GestionnaireCommunaute implements Serializable {

    /** Évolution de la météo, appliquée au début de chaque heure. */
    private final ProfilMeteo profilMeteo;
    /** Membres de la communauté, dans l'ordre d'ajout. */
    private final List<MembreCommunaute> membres = new ArrayList<>();
    /** Batteries partagées par toute la communauté. */
    private final List<Batterie> batteriesCommunautaires = new ArrayList<>();
    /** Résultats du marché, un par heure simulée. */
    private final List<ResultatMarcheHoraire> histResultats = new ArrayList<>();

    /** Zone réseau de la communauté. */
    private final ZoneReseau zoneReseau;
    /** Étape de marché exécutée chaque heure. */
    private final EtapeMarche etapeMarche;
    /** Durée simulée par un appel à {@link #simuler()}. */
    private final PasDeTemps pas;
    /** Début de la prochaine heure à simuler. */
    private LocalDateTime instantCourant;
    /** Charge (kWh) de chaque batterie en état de marche, une table par heure simulée. */
    private final List<Map<Batterie, Double>> histCharges = new ArrayList<>();
    /** Bilans énergétiques, un par heure simulée. */
    private final List<BilanHoraire> histBilans = new ArrayList<>();

    /**
     * Crée un gestionnaire à météo fixe : les conditions de la zone ne changent pas
     * d'elles-mêmes.
     *
     * @param zoneReseau   zone réseau de la communauté
     * @param etapeMarche  étape de marché exécutée chaque heure
     * @param pas          durée simulée par un appel à {@link #simuler()}
     * @param instantDebut instant de la première heure simulée
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public GestionnaireCommunaute(
            ZoneReseau zoneReseau,
            EtapeMarche etapeMarche,
            PasDeTemps pas,
            LocalDateTime instantDebut) {
        this(zoneReseau, etapeMarche, pas, instantDebut, (instant, conditions) -> {
        });
    }

    /**
     * Crée un gestionnaire, sans membre ni batterie communautaire.
     *
     * @param zoneReseau   zone réseau de la communauté
     * @param etapeMarche  étape de marché exécutée chaque heure
     * @param pas          durée simulée par un appel à {@link #simuler()}
     * @param instantDebut instant de la première heure simulée
     * @param profilMeteo  évolution de la météo, appliquée au début de chaque heure
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public GestionnaireCommunaute(
            ZoneReseau zoneReseau,
            EtapeMarche etapeMarche,
            PasDeTemps pas,
            LocalDateTime instantDebut,
            ProfilMeteo profilMeteo) {

        if (zoneReseau == null)
            throw new IllegalArgumentException("Zone réseau obligatoire");
        if (etapeMarche == null)
            throw new IllegalArgumentException("Étape de marché obligatoire");
        if (pas == null)
            throw new IllegalArgumentException("Pas de temps obligatoire");
        if (instantDebut == null)
            throw new IllegalArgumentException("Instant de début obligatoire");
        if (profilMeteo == null)
            throw new IllegalArgumentException("Profil météo obligatoire");
        this.zoneReseau = zoneReseau;
        this.etapeMarche = etapeMarche;
        this.pas = pas;
        this.instantCourant = instantDebut;
        this.profilMeteo = profilMeteo;
    }

    /**
     * Ajoute un membre à la communauté.
     *
     * @param membre membre à ajouter
     * @throws IllegalArgumentException si le membre est nul ou déjà présent
     */
    public void ajouterMembre(MembreCommunaute membre) {
        if (membre == null) {
            throw new IllegalArgumentException("Membre obligatoire");
        }
        if (membres.contains(membre)) {
            throw new IllegalArgumentException("Membre déjà présent");
        }
        membres.add(membre);
    }

    /**
     * Ajoute une batterie partagée par toute la communauté.
     *
     * @param batterie batterie à ajouter
     * @throws IllegalArgumentException si la batterie est nulle ou déjà présente
     */
    public void ajouterBatterieCommunautaire(Batterie batterie) {
        if (batterie == null) {
            throw new IllegalArgumentException("Batterie obligatoire");
        }
        if (batteriesCommunautaires.contains(batterie)) {
            throw new IllegalArgumentException("Batterie déjà présente");
        }
        batteriesCommunautaires.add(batterie);
    }

    /** {@return les membres, dans l'ordre d'ajout (non modifiable)} */
    public List<MembreCommunaute> getMembres() {
        return Collections.unmodifiableList(membres);
    }

    /** {@return les batteries communautaires (non modifiable)} */
    public List<Batterie> getBatteriesCommunautaires() {
        return Collections.unmodifiableList(batteriesCommunautaires);
    }

    /** {@return les résultats du marché, un par heure simulée, dans l'ordre (non modifiable)} */
    public List<ResultatMarcheHoraire> getHistResultats() {
        return Collections.unmodifiableList(histResultats);
    }

    /** {@return la zone réseau de la communauté} */
    public ZoneReseau getZoneReseau() {
        return zoneReseau;
    }

    /** {@return l'étape de marché exécutée chaque heure} */
    public EtapeMarche getEtapeMarche() {
        return etapeMarche;
    }

    /** {@return la durée simulée par un appel à {@link #simuler()}} */
    public PasDeTemps getPas() {
        return pas;
    }

    /** {@return l'instant de la prochaine heure à simuler} */
    public LocalDateTime getInstantCourant() {
        return instantCourant;
    }

    /** {@return la charge (kWh) des batteries à la fin de chaque heure simulée (liste non modifiable)} */
    public List<Map<Batterie, Double>> getHistCharges() {
        return Collections.unmodifiableList(histCharges);
    }

    /** {@return les bilans énergétiques, un par heure simulée, dans l'ordre (non modifiable)} */
    public List<BilanHoraire> getHistBilans() {
        return Collections.unmodifiableList(histBilans);
    }

    /**
     * Suggère le membre qui peut le mieux absorber un excédent ou couvrir un déficit
     * constaté au dernier passage du marché.
     * <p>
     * Pour {@link TypeSuggestion#EXCEDENT}, la suggestion est un membre ayant un déficit
     * non couvert. Pour {@link TypeSuggestion#DEFICIT}, c'est un membre ayant un excédent
     * non vendu. Les paires possibles sont comparées selon l'énergie livrable après pertes
     * réseau; en cas d'égalité, la paire la plus proche est retenue. L'ordre des membres
     * départage une égalité parfaite.
     * On ne propose pas un membre sans contrat valide, puisqu'il ne peut rien échanger.
     *
     * @param type besoin à satisfaire
     * @return le membre suggéré, ou {@link Optional#empty()} si aucun cycle n'a été simulé
     *         ou s'il n'existe pas de paire avec un flux livrable
     * @throws IllegalArgumentException si le type est nul
     */
    public Optional<MembreCommunaute> suggererMembre(TypeSuggestion type) {
        if (type == null) {
            throw new IllegalArgumentException("Type de suggestion obligatoire");
        }
        if (histResultats.isEmpty()) {
            return Optional.empty();
        }

        ResultatMarcheHoraire dernierResultat = histResultats.getLast();
        Map<MembreCommunaute, Double> excedents = dernierResultat.getExcedentsNonVendus();
        Map<MembreCommunaute, Double> deficits = dernierResultat.getDeficitsNonCouverts();
        MembreCommunaute meilleurMembre = null;
        double meilleureEnergieLivrable = 0.0;
        double meilleureDistance = Double.POSITIVE_INFINITY;

        for (Map.Entry<MembreCommunaute, Double> entreeVendeur : excedents.entrySet()) {
            MembreCommunaute vendeur = entreeVendeur.getKey();
            double excedent = entreeVendeur.getValue();
            for (Map.Entry<MembreCommunaute, Double> entreeAcheteur : deficits.entrySet()) {
                MembreCommunaute acheteur = entreeAcheteur.getKey();
                if (dernierResultat.getMembresAvecContratExpire().contains(acheteur)) {
                    continue;
                }
                double deficit = entreeAcheteur.getValue();
                double distance = vendeur.getPosition().calculerDistance(acheteur.getPosition());
                if (!Double.isFinite(distance)) {
                    continue;
                }
                double partLivree = 1.0 - zoneReseau.calculerPertes(distance);
                double energieLivrable = Math.min(excedent * partLivree, deficit);
                if (!Double.isFinite(energieLivrable)
                        || energieLivrable <= ZoneReseau.TOLERANCE_KWH) {
                    continue;
                }

                boolean suggestionMeilleurMembre = meilleurMembre == null
                        || energieLivrable > meilleureEnergieLivrable + ZoneReseau.TOLERANCE_KWH
                        || (Math.abs(energieLivrable - meilleureEnergieLivrable)
                        <= ZoneReseau.TOLERANCE_KWH
                        && distance < meilleureDistance);
                if (suggestionMeilleurMembre) {
                    meilleurMembre = type == TypeSuggestion.EXCEDENT ? acheteur : vendeur;
                    meilleureEnergieLivrable = energieLivrable;
                    meilleureDistance = distance;
                }
            }
        }
        return Optional.ofNullable(meilleurMembre);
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

    /** Somme des sources du membre, hors stockages et voitures, en kWh. */
    private double calculerProduction(MembreCommunaute membre) {
        double production = 0.0;
        for (Producteur producteur : membre.getEquipementsParType(SourceProduction.class)) {
            production += producteur.produireEnergie(instantCourant);

        }
        return production;
    }

    /** Somme des appareils du membre, hors stockages et voitures, en kWh. */
    private double calculerConsommation(MembreCommunaute membre) {
        double consommation = 0.0;
        // Consommation : un seul appel par équipement.
        for (Consommateur consommateur : membre.getEquipementsParType(SourceConsommation.class)) {
            consommation += consommateur.consommerEnergie(instantCourant);
        }

        return consommation;

    }

    /** Énergie totale chargée et déchargée par des stockages, côté réseau, en kWh. */
    private record FluxStockage(double charge, double decharge) {
    }

    /**
     * Charge les batteries avec un excédent ({@code ecart > 0}) ou les décharge pour
     * couvrir un déficit. Chaque batterie traite ce que les précédentes ont laissé.
     */
    private FluxStockage piloterBatteries(List<Batterie> batteries, double ecart) {
        double charge = 0.0;
        double decharge = 0.0;

        for (Batterie batterie : batteries) {
            if (ecart > 0) {
                double stockee = batterie.stocker(ecart);
                charge += stockee;
                ecart -= stockee;
            } else if (ecart < 0) {
                double destockee = batterie.destocker(-ecart);
                decharge += destockee;
                ecart += destockee;
            } else {
                break;
            }
        }

        return new FluxStockage(charge, decharge);
    }

    /**
     * Répercute les flux communautaires sur les bilans restants : la charge est prise
     * aux membres en excédent, la décharge est rendue aux membres en déficit, au prorata
     * de leur part.
     */
    private void repartir(Map<MembreCommunaute, BilanMembre> bilans, FluxStockage flux) {
        if (flux.charge() == 0 && flux.decharge() == 0) {
            return;
        }

        double sommeExcedents = 0.0;
        double sommeDeficits = 0.0;
        for (BilanMembre bilan : bilans.values()) {
            double restant = bilan.bilanRestant();
            if (restant > 0) {
                sommeExcedents += restant;
            } else if (restant < 0) {
                sommeDeficits += restant;
            }
        }

        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilans.entrySet()) {
            BilanMembre b = entree.getValue();
            double restant = b.bilanRestant();
            double nouveauRestant = restant;

            if (flux.charge() > 0 && restant > 0) {
                nouveauRestant = restant - flux.charge() * restant / sommeExcedents;
            } else if (flux.decharge() > 0 && restant < 0) {
                nouveauRestant = restant + flux.decharge() * restant / sommeDeficits;
            }

            if (nouveauRestant != restant) {
                entree.setValue(new BilanMembre(
                        b.production(),
                        b.consommation(),
                        b.charge(),
                        b.decharge(),
                        nouveauRestant));
            }
        }
    }

    /**
     * Charge ou décharge les voitures du membre. Une voiture sous sa réserve se charge en
     * priorité, même si le membre est en déficit. Un seul appel par voiture et par heure,
     * pour respecter sa puissance maximale.
     */
    private FluxStockage piloterVoitures(MembreCommunaute membre, double ecart) {
        double charge = 0.0;
        double decharge = 0.0;

        for (VehiculeElectriqueV2G voiture : membre.getEquipementsParType(VehiculeElectriqueV2G.class)) {
            double besoinReserve = voiture.besoinReserve();

            if (besoinReserve > 0 || ecart > 0) {
                double chargee = voiture.charger(instantCourant, Math.max(besoinReserve, ecart));
                charge += chargee;
                ecart -= chargee;
            } else if (ecart < 0) {
                double injectee = voiture.injecter(instantCourant, -ecart);
                decharge += injectee;
                ecart += injectee;
            }
        }

        return new FluxStockage(charge, decharge);
    }

    /**
     * Reporte les appareils sur le point de démarrer vers l'heure la moins chère de leur
     * fenêtre, selon le contrat du membre. Un appareil démarre comme prévu si la
     * production du membre suffit à l'alimenter, si aucun créneau n'est strictement moins
     * cher, ou si le contrat n'est pas valide sur toute la fenêtre.
     * <p>
     * <b>Approximations :</b> seul le prix de l'heure de démarrage est comparé, et la
     * consommation des autres appareils n'est pas déduite de la production.
     */
    private void decalerAppareils(MembreCommunaute membre, double production) {
        for (ApplianceProgrammable appareil : membre.getEquipementsParType(ApplianceProgrammable.class)) {

            LocalDateTime debut = appareil.getInstantProgramme();
            LocalDateTime limite = appareil.getHeureLimite();

            if (debut == null || limite == null || debut.isAfter(getInstantCourant())
                    || production >= appareil.getPuissanceConsommee()) {
                continue;
            }
            try {
                double prixCourant = membre.getContrat().calculerFacture(1.0, instantCourant);
                double meilleurPrix = prixCourant;
                LocalDateTime meilleurCreneau = null;

                for (LocalDateTime creneau = instantCourant.plusHours(1); !creneau.isAfter(limite);
                     creneau = creneau.plusHours(1)) {
                    double prix = membre.getContrat().calculerFacture(1.0, creneau);
                    if (prix < meilleurPrix) {
                        meilleurPrix = prix;
                        meilleurCreneau = creneau;
                    }
                }
                appareil.decalerSelonPrix(prixCourant, meilleurPrix, meilleurCreneau);
            } catch (ContratInvalideException e) {
                // Contrat invalide sur la fenêtre : l'appareil démarre comme prévu.
            }
        }
    }

    /**
     * Simule une heure complète, dans l'ordre décrit en tête de classe.
     */
    private void simulerHeure() {
        profilMeteo.appliquer(instantCourant, zoneReseau.getFacteursEnvironnementaux());

        Map<MembreCommunaute, BilanMembre> bilans = new LinkedHashMap<>();

        for (MembreCommunaute membre : membres) {
            double production = calculerProduction(membre);
            decalerAppareils(membre, production);
            double consommation = calculerConsommation(membre);

            // Historique du membre : consommation en premier.
            membre.ajouterHistorique(instantCourant, consommation, production);

            double ecart = production - consommation;
            FluxStockage fluxVoitures = piloterVoitures(membre, ecart);
            ecart = ecart - fluxVoitures.charge() + fluxVoitures.decharge();
            FluxStockage fluxBatteries = piloterBatteries(
                    membre.getEquipementsParType(Batterie.class), ecart);

            double charge = fluxVoitures.charge() + fluxBatteries.charge();
            double decharge = fluxVoitures.decharge() + fluxBatteries.decharge();
            double bilanRestant = production - consommation - charge + decharge;

            bilans.put(membre, new BilanMembre(
                    production,
                    consommation,
                    charge,
                    decharge,
                    bilanRestant));
        }

        // Pilotage des batteries communautaires sur le solde global.
        double soldeGlobal = 0.0;
        for (BilanMembre bilanMembre : bilans.values()) {
            soldeGlobal += bilanMembre.bilanRestant();
        }
        FluxStockage fluxCommunautaire = piloterBatteries(batteriesCommunautaires, soldeGlobal);
        repartir(bilans, fluxCommunautaire);
        // Construction du bilan communautaire.
        BilanHoraire bilan = new BilanHoraire(
                instantCourant,
                bilans,
                fluxCommunautaire.charge(),
                fluxCommunautaire.decharge());

        // Exécution du marché.
        ResultatMarcheHoraire resultat = etapeMarche.executer(bilan, zoneReseau);

        // Enregistrement des historiques.
        histBilans.add(bilan);
        histResultats.add(resultat);
        Map<Batterie, Double> charges = new LinkedHashMap<>();
        batteriesCommunautaires.forEach(b -> charges.put(b, b.getEtatCharge()));
        membres.forEach(m -> m.getEquipementsParType(Batterie.class)
                .forEach(b -> charges.put(b, b.getEtatCharge())));
        histCharges.add(charges);

        // Avancement de l'horloge en dernier.
        instantCourant = instantCourant.plusHours(1);
    }
}
