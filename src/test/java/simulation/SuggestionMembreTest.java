package simulation;

import contrats.ContratFixe;
import equipements.SourceConsommation;
import equipements.SourceProduction;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SuggestionMembreTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);

    private ZoneReseau zoneAvecCapaciteLimitee() {
        return new ZoneReseau(0.1, 0.1, new ConditionsEnvironnementales(0, 0, 20));
    }

    private MembreCommunaute membre(ZoneReseau zone, double production, double consommation,
                                    double x, double y) {
        MembreCommunaute membre = new ProsommateurResidentiel(
                new Position(x, y),
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.20),
                0, 1);
        if (production > 0) {
            membre.ajouterEquipement(new ProductionFixe(zone, production));
        }
        if (consommation > 0) {
            membre.ajouterEquipement(new ConsommationFixe(zone, consommation));
        }
        return membre;
    }

    private GestionnaireCommunaute gestionnaire(ZoneReseau zone) {
        return new GestionnaireCommunaute(zone,
                new EtapeMarche(new MarcheEnergie(new PrixFixeCommunautaire(0.20))),
                PasDeTemps.HEURE, INSTANT);
    }

    @Test
    void refuseUnTypeNulEtNeSuggereRienSansResultatDeMarche() {
        GestionnaireCommunaute gestionnaire = gestionnaire(zoneAvecCapaciteLimitee());

        assertThrows(IllegalArgumentException.class, () -> gestionnaire.suggererMembre(null));
        assertEquals(Optional.empty(), gestionnaire.suggererMembre(TypeSuggestion.EXCEDENT));
        assertEquals(Optional.empty(), gestionnaire.suggererMembre(TypeSuggestion.DEFICIT));
    }

    @Test
    void neSuggerePersonneQuandLeDernierMarcheNeLaisseAucunResiduel() {
        ZoneReseau zone = zoneAvecCapaciteLimitee();
        GestionnaireCommunaute gestionnaire = gestionnaire(zone);
        gestionnaire.ajouterMembre(membre(zone, 0, 0, 0, 0));

        gestionnaire.simuler();

        assertEquals(Optional.empty(), gestionnaire.suggererMembre(TypeSuggestion.EXCEDENT));
        assertEquals(Optional.empty(), gestionnaire.suggererMembre(TypeSuggestion.DEFICIT));
    }

    @Test
    void excedentSuggereLeMembreQuiPeutAbsorberLePlusApresPertes() {
        ZoneReseau zone = zoneAvecCapaciteLimitee();
        GestionnaireCommunaute gestionnaire = gestionnaire(zone);
        MembreCommunaute vendeur = membre(zone, 1, 0, 0, 0);
        MembreCommunaute acheteurProche = membre(zone, 0, 1, 0, 0);
        MembreCommunaute acheteurEloigne = membre(zone, 0, 1, 1, 0);
        gestionnaire.ajouterMembre(vendeur);
        gestionnaire.ajouterMembre(acheteurProche);
        gestionnaire.ajouterMembre(acheteurEloigne);

        gestionnaire.simuler();

        assertEquals(Optional.of(acheteurProche),
                gestionnaire.suggererMembre(TypeSuggestion.EXCEDENT));
    }

    @Test
    void deficitSuggereLeVendeurLePlusProcheQuandLenergieLivrableEstEgale() {
        ZoneReseau zone = zoneAvecCapaciteLimitee();
        GestionnaireCommunaute gestionnaire = gestionnaire(zone);
        MembreCommunaute acheteur = membre(zone, 0, 1, 0, 0);
        MembreCommunaute vendeurProche = membre(zone, 1, 0, 0, 0);
        MembreCommunaute vendeurEloigne = membre(zone, 1, 0, 1, 0);
        gestionnaire.ajouterMembre(acheteur);
        gestionnaire.ajouterMembre(vendeurProche);
        gestionnaire.ajouterMembre(vendeurEloigne);

        gestionnaire.simuler();

        assertEquals(Optional.of(vendeurProche),
                gestionnaire.suggererMembre(TypeSuggestion.DEFICIT));
    }

    @Test
    void neSuggereJamaisUnMembreAuContratExpire() {
        ZoneReseau zone = zoneAvecCapaciteLimitee();
        GestionnaireCommunaute gestionnaire = gestionnaire(zone);
        MembreCommunaute vendeur = membre(zone, 1, 0, 0, 0);
        MembreCommunaute expire = membre(zone, 0, 1, 0, 0);
        expire.setContrat(new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 14), 0.20));
        MembreCommunaute eloigne = membre(zone, 0, 1, 1, 0);
        gestionnaire.ajouterMembre(vendeur);
        gestionnaire.ajouterMembre(expire);
        gestionnaire.ajouterMembre(eloigne);

        gestionnaire.simuler();

        assertEquals(Optional.of(eloigne), gestionnaire.suggererMembre(TypeSuggestion.EXCEDENT));
    }

    private static final class ProductionFixe extends SourceProduction {
        private final double puissance;

        private ProductionFixe(ZoneReseau zone, double puissance) {
            super("Production fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKw(LocalDateTime instant) {
            return puissance;
        }
    }

    private static final class ConsommationFixe extends SourceConsommation {
        private final double puissance;

        private ConsommationFixe(ZoneReseau zone, double puissance) {
            super("Consommation fixe", zone, puissance);
            this.puissance = puissance;
        }

        @Override
        protected double puissanceKwConso(LocalDateTime instant) {
            return puissance;
        }

        @Override
        public double besoinEnergie() {
            return puissance;
        }
    }
}
