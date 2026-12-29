package simulation;

import commun.JeuDeTest;
import equipements.Batterie;
import equipements.PanneauSolaire;
import equipements.SourceConsommation;
import equipements.SourceProduction;
import equipements.Stockage;
import equipements.VehiculeElectriqueV2G;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reseau.MeteoJournaliere;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GestionnaireCommunauteTest {

    private static final LocalDateTime DEBUT = JeuDeTest.MIDI;

    private ZoneReseau zone;
    private EtapeMarche etapeMarche;

    @BeforeEach
    void preparer() {
        zone = JeuDeTest.zone(100);
        etapeMarche = new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20)));
    }

    private GestionnaireCommunaute gestionnaire(PasDeTemps pas) {
        return new GestionnaireCommunaute(zone, etapeMarche, pas, DEBUT);
    }

    private Batterie batterie() {
        return new Batterie("Batterie du quartier", zone, 10, 0, 5, 1);
    }

    @Test
    void demarreSansMembreNiBatterieNiHistorique() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);

        assertSame(zone, gestionnaire.getZoneReseau());
        assertSame(etapeMarche, gestionnaire.getEtapeMarche());
        assertEquals(PasDeTemps.HEURE, gestionnaire.getPas());
        assertEquals(DEBUT, gestionnaire.getInstantCourant());
        assertTrue(gestionnaire.getMembres().isEmpty());
        assertTrue(gestionnaire.getBatteriesCommunautaires().isEmpty());
        assertTrue(gestionnaire.getHistBilans().isEmpty());
    }

    @Test
    void refuseLesParametresNulsALaConstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(null, etapeMarche, PasDeTemps.HEURE, DEBUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(zone, null, PasDeTemps.HEURE, DEBUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(zone, etapeMarche, null, DEBUT));
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(zone, etapeMarche, PasDeTemps.HEURE, null));
    }

    @Test
    void ajouteLesMembresDansLOrdreEtRefuseNullEtDoublons() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        MembreCommunaute premier = JeuDeTest.membre(0);
        MembreCommunaute second = JeuDeTest.membre(0);

        gestionnaire.ajouterMembre(premier);
        gestionnaire.ajouterMembre(second);

        assertThrows(IllegalArgumentException.class, () -> gestionnaire.ajouterMembre(null));
        assertThrows(IllegalArgumentException.class, () -> gestionnaire.ajouterMembre(premier));
        assertEquals(List.of(premier, second), gestionnaire.getMembres());
    }

    @Test
    void ajouteLesBatteriesEtRefuseNullEtDoublons() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        Batterie batterie = batterie();

        gestionnaire.ajouterBatterieCommunautaire(batterie);

        assertThrows(IllegalArgumentException.class,
                () -> gestionnaire.ajouterBatterieCommunautaire(null));
        assertThrows(IllegalArgumentException.class,
                () -> gestionnaire.ajouterBatterieCommunautaire(batterie));
        assertEquals(List.of(batterie), gestionnaire.getBatteriesCommunautaires());
    }

    @Test
    void exposeDesListesNonModifiables() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);

        assertThrows(UnsupportedOperationException.class,
                () -> gestionnaire.getMembres().add(JeuDeTest.membre(0)));
        assertThrows(UnsupportedOperationException.class,
                () -> gestionnaire.getBatteriesCommunautaires().add(batterie()));
        assertThrows(UnsupportedOperationException.class,
                () -> gestionnaire.getHistBilans().add(null));
    }

    @Test
    void unPasHeureAvanceDUneHeure() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);

        gestionnaire.simuler();

        assertEquals(DEBUT.plusHours(1), gestionnaire.getInstantCourant());
    }

    @Test
    void unPasJourAvanceDeVingtQuatreHeures() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.JOUR);

        gestionnaire.simuler();

        assertEquals(DEBUT.plusDays(1), gestionnaire.getInstantCourant());
    }

    @Test
    void deuxPasSuccessifsSEnchainent() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);

        gestionnaire.simuler();
        gestionnaire.simuler();

        assertEquals(DEBUT.plusHours(2), gestionnaire.getInstantCourant());
    }

    // --- simulerHeure : production, consommation et marché, sans stockage ---

    /** Source de puissance constante, qui compte ses appels. */
    private static final class SourceFixe extends SourceProduction {
        private final double puissance;
        private int appels;

        SourceFixe(ZoneReseau zone, double puissance) {
            super("Source fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKw(LocalDateTime instant) {
            appels++;
            return puissance;
        }
    }

    /** Appareil de puissance constante, qui compte ses appels. */
    private static final class ConsoFixe extends SourceConsommation {
        private final double puissance;
        private int appels;

        ConsoFixe(ZoneReseau zone, double puissance) {
            super("Conso fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKwConso(LocalDateTime instant) {
            appels++;
            return puissance;
        }

        @Override
        public double besoinEnergie() {
            return puissance;
        }
    }

    @Test
    void additionneTousLesEquipementsDuMembre() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        MembreCommunaute membre = JeuDeTest.membre(0);
        membre.ajouterEquipement(new SourceFixe(zone, 3));
        membre.ajouterEquipement(new SourceFixe(zone, 2));
        membre.ajouterEquipement(new ConsoFixe(zone, 1));
        membre.ajouterEquipement(new ConsoFixe(zone, 0.5));
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        BilanMembre bilan = gestionnaire.getHistBilans().getFirst().getBilansParMembre().get(membre);
        assertEquals(5, bilan.production(), JeuDeTest.DELTA);
        assertEquals(1.5, bilan.consommation(), JeuDeTest.DELTA);
        assertEquals(3.5, bilan.bilanRestant(), JeuDeTest.DELTA);
    }

    @Test
    void unMembreSansEquipementAUnBilanNul() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        MembreCommunaute membre = JeuDeTest.membre(0);
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        assertEquals(new BilanMembre(0, 0, 0, 0, 0),
                gestionnaire.getHistBilans().getFirst().getBilansParMembre().get(membre));
    }

    @Test
    void solliciteChaqueEquipementUneSeuleFoisParHeure() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.JOUR);
        MembreCommunaute membre = JeuDeTest.membre(0);
        SourceFixe source = new SourceFixe(zone, 3);
        ConsoFixe conso = new ConsoFixe(zone, 1);
        membre.ajouterEquipement(source);
        membre.ajouterEquipement(conso);
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        assertEquals(24, source.appels);
        assertEquals(24, conso.appels);
    }

    @Test
    void remplitLHistoriqueDuMembreSansInverserConsommationEtProduction() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        MembreCommunaute membre = JeuDeTest.membre(0);
        membre.ajouterEquipement(new SourceFixe(zone, 3));
        membre.ajouterEquipement(new ConsoFixe(zone, 1));
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        assertEquals(3, membre.getHistProd().get(DEBUT), JeuDeTest.DELTA);
        assertEquals(1, membre.getHistConso().get(DEBUT), JeuDeTest.DELTA);
    }

    @Test
    void unPasJourEnregistreUnBilanEtUnResultatParHeure() {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.JOUR);
        gestionnaire.ajouterMembre(JeuDeTest.membre(0));

        gestionnaire.simuler();

        assertEquals(24, gestionnaire.getHistBilans().size());
        assertEquals(24, gestionnaire.getHistResultats().size());
        for (int heure = 0; heure < 24; heure++) {
            assertEquals(DEBUT.plusHours(heure), gestionnaire.getHistBilans().get(heure).getInstant());
            assertEquals(DEBUT.plusHours(heure), gestionnaire.getHistResultats().get(heure).getInstant());
        }
        assertThrows(UnsupportedOperationException.class,
                () -> gestionnaire.getHistResultats().add(null));
    }

    /**
     * Prix du marché : 0,20 €/kWh, sans pertes. Le vendeur (solde 0 €) produit 5
     * kWh et en
     * consomme 1 par heure ; l'acheteur (solde 10 €) consomme 3 kWh par heure.
     */
    private void verifierEchange(PasDeTemps pas, double soldeVendeur, double soldeAcheteur,
            double excedentDerniereHeure) {
        GestionnaireCommunaute gestionnaire = gestionnaire(pas);
        MembreCommunaute vendeur = JeuDeTest.membre(0);
        vendeur.ajouterEquipement(new SourceFixe(zone, 5));
        vendeur.ajouterEquipement(new ConsoFixe(zone, 1));
        MembreCommunaute acheteur = JeuDeTest.membre(10);
        acheteur.ajouterEquipement(new ConsoFixe(zone, 3));
        gestionnaire.ajouterMembre(vendeur);
        gestionnaire.ajouterMembre(acheteur);

        gestionnaire.simuler();

        ResultatMarcheHoraire derniere = gestionnaire.getHistResultats().getLast();
        assertEquals(soldeVendeur, vendeur.getSolde(), JeuDeTest.DELTA);
        assertEquals(soldeAcheteur, acheteur.getSolde(), JeuDeTest.DELTA);
        assertEquals(excedentDerniereHeure, derniere.getExcedentsNonVendus().get(vendeur), JeuDeTest.DELTA);
        assertTrue(derniere.getDeficitsNonCouverts().isEmpty());
    }

    @Test
    void echangeEntreDeuxMembresPendantUneHeure() {
        double soldeVendeur = 0.6;
        double soldeAcheteur = 9.4;
        double excedent = 1;

        verifierEchange(PasDeTemps.HEURE, soldeVendeur, soldeAcheteur, excedent);
    }

    @Test
    void echangeEntreDeuxMembresPendantUnJour() {
        double soldeVendeur = 14.4;
        double soldeAcheteur = -4.4;
        double excedent = 1;

        verifierEchange(PasDeTemps.JOUR, soldeVendeur, soldeAcheteur, excedent);
    }

    // --- Batteries domestiques ---

    /**
     * @return membre qui produit et consomme ces énergies chaque heure, avec ses
     *         batteries et voitures
     */
    private MembreCommunaute membreEquipe(double production, double consommation, Stockage... stockages) {
        MembreCommunaute membre = JeuDeTest.membre(0);
        if (production > 0)
            membre.ajouterEquipement(new SourceFixe(zone, production));
        if (consommation > 0)
            membre.ajouterEquipement(new ConsoFixe(zone, consommation));
        for (Stockage stockage : stockages) {
            membre.ajouterEquipement(stockage);
        }
        return membre;
    }

    /** @return bilan de ce membre, seul dans la communauté, après une heure */
    private BilanMembre bilanApresUneHeure(MembreCommunaute membre) {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        gestionnaire.ajouterMembre(membre);
        gestionnaire.simuler();
        return gestionnaire.getHistBilans().getFirst().getBilansParMembre().get(membre);
    }

    /** @return batterie neuve et vide, de 10 kWh, sans usure */
    private Batterie batterieDomestique(double puissanceMax, double rendement) {
        return new Batterie("Batterie domestique", zone, 10, 0, puissanceMax, rendement);
    }

    @Test
    void uneBatterieVideNeCouvreAucunDeficit() {
        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 3, batterieDomestique(5, 1)));

        assertEquals(new BilanMembre(0, 3, 0, 0, -3), bilan);
    }

    @Test
    void uneBatteriePleineLaisseToutLExcedentAuMarche() {
        Batterie pleine = batterieDomestique(10, 1);
        pleine.stocker(10);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(4, 0, pleine));

        assertEquals(new BilanMembre(4, 0, 0, 0, 4), bilan);
    }

    @Test
    void uneBatterieNeBougePasQuandLeMembreEstALEquilibre() {
        Batterie batterie = batterieDomestique(5, 1);
        batterie.stocker(5);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(2, 2, batterie));

        assertEquals(new BilanMembre(2, 2, 0, 0, 0), bilan);
        assertEquals(5, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    @Test
    void lesFluxDeBatterieNEntrentPasDansLHistoriqueDuMembre() {
        MembreCommunaute membre = membreEquipe(4, 1, batterieDomestique(5, 1));

        bilanApresUneHeure(membre);

        assertEquals(4, membre.getHistProd().get(DEBUT), JeuDeTest.DELTA);
        assertEquals(1, membre.getHistConso().get(DEBUT), JeuDeTest.DELTA);
    }

    @Test
    void uneVoitureBrancheeNeCompteNiEnProductionNiEnConsommation() {
        VehiculeElectriqueV2G voiture = new VehiculeElectriqueV2G("Voiture", zone, 40, 0, 7, 1, 0);
        voiture.stocker(7);
        voiture.activer();
        MembreCommunaute membre = membreEquipe(0, 0);
        membre.ajouterEquipement(voiture);

        BilanMembre bilan = bilanApresUneHeure(membre);

        assertEquals(0, bilan.production(), JeuDeTest.DELTA);
        assertEquals(0, bilan.consommation(), JeuDeTest.DELTA);
    }

    /** Excédent de 4 kWh, batterie vide de 5 kW, rendement 0,8. */
    @Test
    void unExcedentChargeLaBatterieAvecSonRendement() {
        Batterie batterie = batterieDomestique(5, 0.8);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(5, 1, batterie));

        assertEquals(4, bilan.charge(), JeuDeTest.DELTA);
        assertEquals(0, bilan.bilanRestant(), JeuDeTest.DELTA);
        assertEquals(3.2, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    /**
     * Déficit de 3 kWh, batterie de 5 kW, rendement 0,8, qui a déjà pris 5 kWh au
     * réseau.
     */
    @Test
    void unDeficitDechargeLaBatterieAvecSonRendement() {
        Batterie batterie = batterieDomestique(5, 0.8);
        batterie.stocker(5); // 5 × 0,8 = 4 kWh dans la batterie

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 3, batterie));

        assertEquals(3, bilan.decharge(), JeuDeTest.DELTA);
        assertEquals(0, bilan.bilanRestant(), JeuDeTest.DELTA);
        // Livrer 3 kWh en retire 3 / 0,8 = 3,75 : il reste 4 - 3,75.
        assertEquals(0.25, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    /** Excédent de 4 kWh, deux batteries vides de 3 kW, rendement 1. */
    @Test
    void laDeuxiemeBatteriePrendSeulementCeQueLaPremiereALaisse() {
        Batterie premiere = batterieDomestique(3, 1);
        Batterie seconde = batterieDomestique(3, 1);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(4, 0, premiere, seconde));

        assertEquals(4, bilan.charge(), JeuDeTest.DELTA);
        assertEquals(0, bilan.bilanRestant(), JeuDeTest.DELTA);
        assertEquals(3, premiere.getEtatCharge(), JeuDeTest.DELTA);
        assertEquals(1, seconde.getEtatCharge(), JeuDeTest.DELTA);
    }

    /**
     * @return voiture branchée de 40 kWh et 7 kW, sans usure, qui a déjà pris
     *         {@code energiePrise} kWh au réseau (7 au plus)
     */
    private VehiculeElectriqueV2G voiture(double reserve, double rendement, double energiePrise) {
        VehiculeElectriqueV2G voiture = new VehiculeElectriqueV2G("Voiture", zone, 40, 0, 7, rendement, reserve);
        voiture.stocker(energiePrise);
        voiture.activer();
        return voiture;
    }

    @Test
    void uneVoitureNInjecteQueLeDeficit() {
        VehiculeElectriqueV2G voiture = voiture(1, 1, 7);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 2, voiture));

        assertEquals(new BilanMembre(0, 2, 0, 2, 0), bilan);
        assertEquals(5, voiture.getEtatCharge(), JeuDeTest.DELTA);
    }

    @Test
    void uneVoitureCouvreToutLeDeficitMalgreSonRendement() {
        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 2, voiture(1, 0.8, 7)));

        assertEquals(2, bilan.decharge(), JeuDeTest.DELTA);
        assertEquals(0, bilan.bilanRestant(), JeuDeTest.DELTA);
    }

    @Test
    void uneVoitureNeChargeQueLExcedent() {
        BilanMembre bilan = bilanApresUneHeure(membreEquipe(2, 0, voiture(0, 1, 0)));

        assertEquals(new BilanMembre(2, 0, 2, 0, 0), bilan);
    }

    @Test
    void uneVoitureSousSaReserveSeChargeMemeEnDeficit() {
        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 2, voiture(5, 1, 0)));

        assertEquals(new BilanMembre(0, 2, 5, 0, -7), bilan);
    }

    @Test
    void uneVoitureNeDepassePasSaPuissanceEntreReserveEtExcedent() {
        BilanMembre bilan = bilanApresUneHeure(membreEquipe(20, 0, voiture(5, 1, 0)));

        assertEquals(new BilanMembre(20, 0, 7, 0, 13), bilan);
    }

    @Test
    void uneVoitureDebrancheeNeFaitRien() {
        VehiculeElectriqueV2G voiture = voiture(0, 1, 7);
        voiture.desactiver();

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 2, voiture));

        assertEquals(new BilanMembre(0, 2, 0, 0, -2), bilan);
    }

    @Test
    void uneVoitureQuiPartNeFaitRienEtSeDebranche() {
        VehiculeElectriqueV2G voiture = voiture(0, 1, 7);
        voiture.reprogrammer(DEBUT);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 2, voiture));

        assertEquals(new BilanMembre(0, 2, 0, 0, -2), bilan);
        assertFalse(voiture.estActif());
    }

    @Test
    void laVoiturePasseAvantLaBatterie() {
        VehiculeElectriqueV2G voiture = voiture(0, 1, 0);
        Batterie batterie = batterieDomestique(5, 1);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(8, 0, batterie, voiture));

        assertEquals(new BilanMembre(8, 0, 8, 0, 0), bilan);
        assertEquals(7, voiture.getEtatCharge(), JeuDeTest.DELTA);
        assertEquals(1, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    /**
     * Déficit de 3 kWh, rendements de 0,8. La voiture a pris 5 kWh au réseau et
     * garde
     * 3 kWh de réserve ; la batterie (5 kW) a pris 5 kWh au réseau.
     */
    @Test
    void laBatterieCompleteCeQueLaVoitureNePeutPasInjecter() {
        VehiculeElectriqueV2G voiture = voiture(3, 0.8, 5);
        Batterie batterie = batterieDomestique(5, 0.8);
        batterie.stocker(5);

        BilanMembre bilan = bilanApresUneHeure(membreEquipe(0, 3, voiture, batterie));

        assertEquals(3, bilan.decharge(), JeuDeTest.DELTA);
        assertEquals(3, voiture.getEtatCharge(), JeuDeTest.DELTA);
        assertEquals(1.25, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    // --- Batterie communautaire ---

    /** @return batterie communautaire neuve et vide, de 20 kWh, sans usure ni pertes */
    private Batterie batterieCommune(double puissanceMax) {
        return new Batterie("Batterie du quartier", zone, 20, 0, puissanceMax, 1);
    }

    /** @return membre dont l'écart production - consommation vaut {@code ecart} */
    private MembreCommunaute membreAvecEcart(double ecart) {
        return membreEquipe(Math.max(0, ecart), Math.max(0, -ecart));
    }

    /** Simule une heure et vérifie les flux communautaires et les bilans restants. */
    private void verifierPartage(List<Batterie> batteries, List<MembreCommunaute> membres,
            double charge, double decharge, double... restants) {
        GestionnaireCommunaute gestionnaire = gestionnaire(PasDeTemps.HEURE);
        batteries.forEach(gestionnaire::ajouterBatterieCommunautaire);
        membres.forEach(gestionnaire::ajouterMembre);

        gestionnaire.simuler();

        BilanHoraire bilan = gestionnaire.getHistBilans().getFirst();
        assertEquals(charge, bilan.getChargeCommunautaire(), JeuDeTest.DELTA);
        assertEquals(decharge, bilan.getDechargeCommunautaire(), JeuDeTest.DELTA);
        for (int i = 0; i < restants.length; i++) {
            assertEquals(restants[i], bilan.getBilansParMembre().get(membres.get(i)).bilanRestant(),
                    JeuDeTest.DELTA, "membre " + i);
        }
    }

    /** Surplus global de 6 kWh, pris à 10/12 au premier membre et à 2/12 au troisième. */
    @Test
    void leSurplusGlobalEstStockeAuProrataDesExcedents() {
        verifierPartage(List.of(batterieCommune(10)),
                List.of(membreAvecEcart(10), membreAvecEcart(-6), membreAvecEcart(2)),
                6, 0, 5, -6, 1);
    }

    /** Manque global de 4 kWh, rendu à 6/8 au premier membre et à 2/8 au deuxième. */
    @Test
    void leManqueGlobalEstRenduAuProrataDesDeficits() {
        Batterie batterie = batterieCommune(10);
        batterie.stocker(10);

        verifierPartage(List.of(batterie),
                List.of(membreAvecEcart(-6), membreAvecEcart(-2), membreAvecEcart(4)),
                0, 4, -3, -1, 4);
        assertEquals(6, batterie.getEtatCharge(), JeuDeTest.DELTA);
    }

    @Test
    void laBatterieCommuneLaisseAuMarcheCeQuiDepasseSaPuissance() {
        verifierPartage(List.of(batterieCommune(6)),
                List.of(membreAvecEcart(10), membreAvecEcart(2)),
                6, 0, 5, 1);
    }

    @Test
    void laBatterieCommuneNeBougePasQuandLaCommunauteEstALEquilibre() {
        Batterie batterie = batterieCommune(10);
        batterie.stocker(10);

        verifierPartage(List.of(batterie),
                List.of(membreAvecEcart(5), membreAvecEcart(-5)),
                0, 0, 5, -5);
    }

    @Test
    void deuxBatteriesCommunesSePartagentLeSurplus() {
        Batterie premiere = batterieCommune(3);
        Batterie seconde = batterieCommune(3);

        verifierPartage(List.of(premiere, seconde), List.of(membreAvecEcart(4)), 4, 0, 0);
        assertEquals(3, premiere.getEtatCharge(), JeuDeTest.DELTA);
        assertEquals(1, seconde.getEtatCharge(), JeuDeTest.DELTA);
    }

    @Test
    void laBatterieCommunePasseApresCelleDuMembre() {
        verifierPartage(List.of(batterieCommune(10)),
                List.of(membreEquipe(5, 0, batterieDomestique(3, 1))),
                2, 0, 0);
    }

    // --- Météo ---

    /** Panneau de 10 m² et de rendement 0,2 : 2 kWh à midi sous 1000 W/m². */
    @Test
    void leProfilMeteoFaitVarierLaProductionAuCoursDeLaJournee() {
        LocalDateTime minuit = DEBUT.toLocalDate().atStartOfDay();
        GestionnaireCommunaute gestionnaire = new GestionnaireCommunaute(zone, etapeMarche,
                PasDeTemps.JOUR, minuit, new MeteoJournaliere(1000, 0, 15, 5));
        MembreCommunaute membre = JeuDeTest.membre(0);
        membre.ajouterEquipement(new PanneauSolaire("Panneau", zone, 3, 10, 0.2));
        gestionnaire.ajouterMembre(membre);

        gestionnaire.simuler();

        assertEquals(0, membre.getHistProd().get(minuit), JeuDeTest.DELTA);
        assertEquals(1, membre.getHistProd().get(minuit.plusHours(8)), JeuDeTest.DELTA);
        assertEquals(2, membre.getHistProd().get(minuit.plusHours(12)), JeuDeTest.DELTA);
        assertEquals(0, membre.getHistProd().get(minuit.plusHours(22)), JeuDeTest.DELTA);
    }

    @Test
    void sansProfilLaMeteoResteFixe() {
        zone.getFacteursEnvironnementaux().setEnsoleillement(321);

        gestionnaire(PasDeTemps.JOUR).simuler();

        assertEquals(321, zone.getFacteursEnvironnementaux().getEnsoleillement(), JeuDeTest.DELTA);
    }

    @Test
    void refuseUnProfilMeteoNul() {
        assertThrows(IllegalArgumentException.class,
                () -> new GestionnaireCommunaute(zone, etapeMarche, PasDeTemps.HEURE, DEBUT, null));
    }
}
