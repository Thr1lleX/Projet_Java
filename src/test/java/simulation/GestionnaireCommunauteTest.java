package simulation;

import commun.JeuDeTest;
import equipements.Batterie;
import equipements.SourceConsommation;
import equipements.SourceProduction;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
}
